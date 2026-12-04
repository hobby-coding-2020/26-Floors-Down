# 스토어 패키지 생성 · Package for Microsoft Store

Partner Center에서 PC용 **GDK Game** 상품을 만든 후 진행합니다. 가격은 무료로 설정합니다. 2026년 10월 GDK 명령 환경에서 PowerShell을 열고 저장소 루트에서 아래 명령을 실행합니다. Windows 10 배포 테스트는 빌드 18362 이상에서 진행합니다.

After the owner creates a PC **GDK Game** in Partner Center, set its price to Free. Open PowerShell from the October 2026 GDK command environment and run the commands below from the repository root. They use the GDK's original MSIXVC format. [Microsoft PC publishing guide](https://learn.microsoft.com/en-us/windows/apps/publish/whats-new-game-publishing) · [GDK packaging guide](https://learn.microsoft.com/en-us/gaming/gdk/docs/features/common/packaging/overviews/packaging-getting-started-for-pc?view=gdk-2610)

먼저 Windows x64 PC에서 Java 런타임이 들어 있는 실행 폴더를 만듭니다. 빌드는 Temurin JDK 17.0.20.1을 내려받아 런타임으로 넣고, 결과는 `desktop\build\jpackage\26 Floors Down\`에 생깁니다. First build the self-contained app image on Windows x64. The build downloads Temurin JDK 17.0.20.1 for the bundled runtime.

```powershell
.\gradlew.bat :core:test :desktop:test :desktop:jpackageImage
```

1. `Copy-Item .\packaging\microsoft\identity.example.json .\MicrosoftGame.local.json`
2. 로컬 파일에 상품의 실제 값을 입력합니다. Copy `Name` and `Publisher` from `Package/Identity`, `PublisherDisplayName` from `Package/Properties`, and the product's `StoreId`. `DisplayName`은 Partner Center에서 예약한 상품 이름과 정확히 같아야 합니다. Set `DisplayName` to the exact reserved product name; it is what Start and the Store show. If assigned, copy both `MSAAppId` and `TitleId` as strings. Keep both empty for a PC-only product without Xbox service IDs.

패키지 버전은 빌드된 jar의 `Specification-Version`(`build.gradle`의 `appVersionName`)에 `.0`을 붙여 자동으로 정해집니다. 업데이트를 제출할 때마다 `appVersionName`을 올리고 다시 빌드합니다. The package version is `appVersionName` plus `.0`, read from the built jar. The Store rejects an update whose version is not higher, so raise `appVersionName` and rebuild before each submission.
3. 테스트 패키지를 만듭니다. Build the sideload package.

```powershell
.\packaging\microsoft\Pack.ps1 -IdentityFile .\MicrosoftGame.local.json
```

출력된 `package` 폴더의 `.msixvc` 파일을 개발자 모드를 켠 Windows PC에 설치합니다. Install the test package using its actual path, then launch the game from Start. The `--bootstrapper` option exercises the Store launch flow.

```powershell
wdapp install --bootstrapper "C:\path\to\test-package.msixvc"
```

Windows 확인을 마치면 같은 실행 폴더와 식별값으로 제출용 암호화를 적용합니다. After the Windows checks, run the following to produce submission-encrypted files in a separate output folder.

```powershell
.\packaging\microsoft\Pack.ps1 -IdentityFile .\MicrosoftGame.local.json -Submission
```

기본 제출 모드는 `/l`을 사용합니다. 기존 GDK 키를 사용하려면 `-KeyFile C:\private\game.lekb`를 추가합니다. 제출 후보는 실제 상품 식별값으로 생성된 `.msixvc`, `.ekb`, 통과한 `Validator_*.xml`, Windows 테스트 기록을 함께 보관합니다.

The script prints the package SHA-256 and the path under `desktop/build/gdk/`. The sideload package uses test encryption. Submission uses `/l`, or `/lk` with an existing private LEKB. Keep the encrypted MSIXVC, EKB, passing validator XML and Windows test record together. Review any validator warnings. The owner handles Store submission. [Package validation and required files](https://learn.microsoft.com/en-us/xbox/game-publishing/concepts/packages-overview)

## Windows 실기 확인 · USER CHECK

- Java가 설치되지 않은 별도 테스트 계정에서 첫 실행과 튜토리얼 종료 후 타이틀 복귀를 확인합니다. Start the standalone image on a PC without a system Java installation. Open the tutorial and return to the title.
- 한국어와 영어에서 메뉴와 게임 글꼴, 키보드 이동, 마우스 선택, 음악을 확인합니다. Switch languages, move with the keyboard, select with the mouse and listen to the soundtrack.
- 네트워크를 끈 뒤 일반 게임을 시작하고 층과 소지품을 기록합니다. 종료 후 같은 슬롯을 열어 이어하고, 앙크가 없는 캐릭터가 사망하면 광고 없이 게임오버가 표시되는지 확인합니다. Offline, start an ordinary run, record the floor and inventory, quit, resume the same slot and verify both. Die without an Ankh and check that game over appears directly.
- 실제 식별값으로 만든 테스트 패키지를 설치한 뒤 시작 메뉴에서 같은 항목을 반복합니다. Record the tested source revision, Windows build, JDK and GDK versions, package hash, Start menu launch, offline resume and validator result.

## 제출 전 확인 · SUBMISSION CHECKLIST

- **GPL 소스 공개 · Corresponding source.** 제출하는 빌드와 정확히 같은 소스를 <https://github.com/hobby-coding-2020/26-Floors-Down>에 공개한 뒤 심사를 요청합니다. 게임의 소개 화면과 Store 설명에도 이 주소를 적습니다. Make the exact source of the submitted build public at that repository before requesting review, and give the same URL in the Store description.
- **서드파티 고지 · Third-party notices.** `Pack.ps1`이 게임의 `LICENSE.txt`와 [동봉 라이브러리 고지](../../docs/licenses/README.md)(`licenses\`)를 패키지에 넣고, OpenJDK 고지는 `runtime\legal\`에 들어 있습니다. 라이브러리를 추가하거나 버전을 바꾸면 `.\gradlew.bat :desktop:dependencies --configuration runtimeClasspath`로 목록을 확인하고 고지 문서를 함께 고칩니다. The package carries `LICENSE.txt`, `licenses\` and `runtime\legal\`. Update the notices whenever a shipped library changes.
- **라이선스 조건 · License terms.** Partner Center의 추가 라이선스 조건에 GPLv3 전문 또는 링크를 지정합니다. 비워 두면 Microsoft 표준 애플리케이션 라이선스 조건이 적용되며, 그 제한은 GPLv3 제10조와 충돌할 수 있습니다. Provide GPLv3 as the product's own license terms so the Standard Application License Terms do not apply.
- **개인정보처리방침 · Privacy policy.** Partner Center에 <https://26-floors-down.netlify.app/>를 입력합니다. 원본은 `docs/privacy-site/`입니다. Enter that URL; its source is `docs/privacy-site/`.
- **연령 등급 · Age rating.** IARC 설문을 작성합니다. 광고, 결제, 사용자 간 통신, 위치 정보가 모두 없음을 선택합니다. Complete the IARC questionnaire: no ads, purchases, user interaction or location.
- **원작 표기 · Attribution.** Store 설명에 Shattered Pixel Dungeon(Evan Debenham) 기반 GPL 게임임을 밝히고, 스크린샷은 이 게임만의 기능을 보여줍니다. State in the description that the game is a GPL derivative of Shattered Pixel Dungeon, and show this game's own features in screenshots.
- **저장 위치 · Save location.** 2026-12-03 테스트 패키지 확인 결과, 패키지로 설치한 게임도 일반 데스크톱판과 같은 Windows 사용자 폴더(`%APPDATA%`)에 저장하며 패키지 전용 폴더로 옮겨지지 않습니다. 게임을 삭제해도 기록은 남습니다. 패키지로 설치한 게임에서 런을 저장하고 종료한 뒤 이어하기를 확인합니다. Verified 2026-12-03: the packaged game writes to the same `%APPDATA%` folder as the desktop build, with no package redirection, so records survive uninstall. Still confirm that resume works.
