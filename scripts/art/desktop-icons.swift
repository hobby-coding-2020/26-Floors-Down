// DIST-03-C: mechanical macOS conversion of the approved opaque Soul Orb source.
// Run from the repository root:
// swift -module-cache-path /tmp/shadow-icon-cache scripts/art/desktop-icons.swift OUTPUT_DIRECTORY
// OUTPUT_DIRECTORY must not exist. This tool never overwrites production assets.
import Foundation
import CoreGraphics
import ImageIO
import CryptoKit

func require(_ condition: Bool, _ message: String) {
    guard condition else { fatalError(message) }
}

func run(_ executable: String, _ arguments: [String]) throws {
    let process = Process()
    process.executableURL = URL(fileURLWithPath: executable)
    process.arguments = arguments
    process.standardOutput = FileHandle.nullDevice
    try process.run()
    process.waitUntilExit()
    require(process.terminationStatus == 0, "\(executable) failed")
}

func digest(_ data: Data) -> String {
    SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
}

func decode(_ url: URL) -> CGImage {
    guard let source = CGImageSourceCreateWithURL(url as CFURL, nil),
          let image = CGImageSourceCreateImageAtIndex(source, 0, nil) else {
        fatalError("Cannot decode \(url.path)")
    }
    return image
}

// Render into explicit sRGB RGBA8. Source and resamples are opaque, so
// premultiplication cannot alter RGB values. No crop, mask, or decoration.
func rgba(_ image: CGImage) -> [UInt8] {
    var pixels = [UInt8](repeating: 0, count: image.width * image.height * 4)
    pixels.withUnsafeMutableBytes { bytes in
        let context = CGContext(data: bytes.baseAddress, width: image.width,
                                height: image.height, bitsPerComponent: 8,
                                bytesPerRow: image.width * 4,
                                space: CGColorSpace(name: CGColorSpace.sRGB)!,
                                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
                                    | CGBitmapInfo.byteOrder32Big.rawValue)!
        context.draw(image, in: CGRect(x: 0, y: 0, width: image.width, height: image.height))
    }
    return pixels
}

func encodeRGBA(_ input: URL, _ output: URL, _ size: Int) throws {
    let decoded = decode(input)
    require(decoded.width == size && decoded.height == size, "Wrong resized dimensions")
    let pixels = rgba(decoded)
    require(stride(from: 3, to: pixels.count, by: 4).allSatisfy { pixels[$0] == 255 },
            "Opaque source unexpectedly gained transparency")
    let provider = CGDataProvider(data: Data(pixels) as CFData)!
    let image = CGImage(width: size, height: size, bitsPerComponent: 8,
                        bitsPerPixel: 32, bytesPerRow: size * 4,
                        space: CGColorSpace(name: CGColorSpace.sRGB)!,
                        bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.last.rawValue),
                        provider: provider, decode: nil, shouldInterpolate: false,
                        intent: .defaultIntent)!
    let destination = CGImageDestinationCreateWithURL(output as CFURL, "public.png" as CFString, 1, nil)!
    CGImageDestinationAddImage(destination, image, nil)
    require(CGImageDestinationFinalize(destination), "PNG encoding failed")
    require(rgba(decode(output)) == pixels, "RGBA encoding changed pixels")
    let png = try Data(contentsOf: output)
    require(png[24] == 8 && png[25] == 6 && png[28] == 0, "Expected RGBA8 noninterlaced PNG")
}

func appendLE(_ value: Int, bytes: Int, to data: inout Data) {
    for shift in 0..<bytes { data.append(UInt8((value >> (shift * 8)) & 255)) }
}

func bigEndian32(_ data: Data, _ offset: Int) -> Int {
    (0..<4).reduce(0) { ($0 << 8) | Int(data[offset + $1]) }
}

require(CommandLine.arguments.count == 2, "Usage: swift scripts/art/desktop-icons.swift OUTPUT_DIRECTORY")
let fm = FileManager.default
let source = URL(fileURLWithPath: "docs/art/branding/soul-orb-icon-v1.png")
let sourceBytes = try Data(contentsOf: source)
require(digest(sourceBytes) == "f94bf5d6ea1e36120de83761b32f8e575eda8ba710baf3deca27da7911c20c9c",
        "Approved source digest mismatch")
require(decode(source).width == 1254 && decode(source).height == 1254, "Wrong source dimensions")
let output = URL(fileURLWithPath: CommandLine.arguments[1], isDirectory: true)
require(!fm.fileExists(atPath: output.path), "Output directory already exists")
try fm.createDirectory(at: output, withIntermediateDirectories: false)
let work = output.appendingPathComponent("conversion", isDirectory: true)
try fm.createDirectory(at: work, withIntermediateDirectories: false)
let sizes = [16, 32, 48, 64, 128, 256, 512, 1024]
for size in sizes {
    let resized = work.appendingPathComponent("resized_\(size).png")
    let target = output.appendingPathComponent("icon_\(size).png")
    try run("/usr/bin/sips", ["-z", "\(size)", "\(size)", source.path, "--out", resized.path])
    try encodeRGBA(resized, target, size)
}

// Six PNG-compressed Windows entries; the payloads are the exact standalone PNGs.
let windowsSizes = Array(sizes.prefix(6))
let payloads = try windowsSizes.map { try Data(contentsOf: output.appendingPathComponent("icon_\($0).png")) }
var ico = Data([0, 0, 1, 0, 6, 0])
var offset = 6 + windowsSizes.count * 16
for (size, payload) in zip(windowsSizes, payloads) {
    ico.append(contentsOf: [UInt8(size % 256), UInt8(size % 256), 0, 0])
    appendLE(1, bytes: 2, to: &ico)
    appendLE(32, bytes: 2, to: &ico)
    appendLE(payload.count, bytes: 4, to: &ico)
    appendLE(offset, bytes: 4, to: &ico)
    offset += payload.count
}
for payload in payloads { ico.append(payload) }
require(ico.count == offset, "ICO length mismatch")
try ico.write(to: output.appendingPathComponent("windows.ico"))

// Apple's conventional five logical sizes, each with 1x and 2x artwork.
let iconset = work.appendingPathComponent("SoulOrb.iconset", isDirectory: true)
try fm.createDirectory(at: iconset, withIntermediateDirectories: false)
var expected: [String: Int] = [:]
for logical in [16, 32, 128, 256, 512] {
    for scale in [1, 2] {
        let name = "icon_\(logical)x\(logical)\(scale == 2 ? "@2x" : "").png"
        expected[name] = logical * scale
        try fm.copyItem(at: output.appendingPathComponent("icon_\(logical * scale).png"),
                        to: iconset.appendingPathComponent(name))
    }
}
let icnsURL = output.appendingPathComponent("mac.icns")
try run("/usr/bin/iconutil", ["-c", "icns", iconset.path, "-o", icnsURL.path])
let icns = try Data(contentsOf: icnsURL)
require(icns.prefix(4) == Data("icns".utf8) && bigEndian32(icns, 4) == icns.count,
        "ICNS header length mismatch")
var cursor = 8
var types: [String] = []
let pngTypes = ["ic11": 32, "ic12": 64, "ic07": 128, "ic13": 256,
                "ic08": 256, "ic14": 512, "ic09": 512, "ic10": 1024]
while cursor < icns.count {
    require(cursor + 8 <= icns.count, "Truncated ICNS entry")
    let length = bigEndian32(icns, cursor + 4)
    require(length >= 8 && cursor + length <= icns.count, "Invalid ICNS entry length")
    let type = String(decoding: icns[cursor..<(cursor + 4)], as: UTF8.self)
    types.append(type)
    let payload = Data(icns[(cursor + 8)..<(cursor + length)])
    if let size = pngTypes[type] {
        require(payload == (try Data(contentsOf: output.appendingPathComponent("icon_\(size).png"))),
                "ICNS PNG payload differs: \(type)")
    } else if type == "ic04" || type == "ic05" {
        let size = type == "ic04" ? 16 : 32
        require(payload.prefix(4) == Data("ARGB".utf8), "Expected ARGB small ICNS entry")
        var planes: [UInt8] = []
        var position = 4
        while position < payload.count {
            let code = Int(payload[position])
            position += 1
            let count = code < 128 ? code + 1 : code - 125
            let consumed = code < 128 ? count : 1
            require(position + consumed <= payload.count, "Truncated ARGB packet")
            if code < 128 {
                planes.append(contentsOf: payload[position..<(position + count)])
            } else {
                planes.append(contentsOf: repeatElement(payload[position], count: count))
            }
            position += consumed
        }
        require(planes.count == size * size * 4, "Wrong ARGB decoded length")
        let wanted = rgba(decode(output.appendingPathComponent("icon_\(size).png")))
        for pixel in 0..<(size * size) {
            for channel in 0..<4 {
                require(planes[((channel + 1) % 4) * size * size + pixel] == wanted[pixel * 4 + channel],
                        "Stored ARGB pixels differ: \(type)")
            }
        }
    } else {
        require(type == "info", "Unexpected ICNS entry: \(type)")
    }
    cursor += length
}
require(cursor == icns.count, "Unparsed ICNS trailer")
require(Set(types) == Set(pngTypes.keys).union(["ic04", "ic05", "info"]) && types.count == 11,
        "Wrong ICNS representation set")
let roundtrip = work.appendingPathComponent("roundtrip.iconset", isDirectory: true)
try run("/usr/bin/iconutil", ["-c", "iconset", icnsURL.path, "-o", roundtrip.path])
let recovered = try fm.contentsOfDirectory(atPath: roundtrip.path).filter { $0.hasSuffix(".png") }
require(Set(recovered) == Set(expected.keys), "Native ICNS roundtrip lost or added representations")
for name in recovered {
    let image = decode(roundtrip.appendingPathComponent(name))
    let size = expected[name]!
    require(image.width == size && image.height == size, "Wrong ICNS dimensions: \(name)")
    let actual = rgba(image)
    let wanted = rgba(decode(output.appendingPathComponent("icon_\(size).png")))
    let differences = zip(actual, wanted).enumerated().filter { $0.element.0 != $0.element.1 }
    // iconutil Tools-372.0 exports legacy ARGB's final blue channel as zero.
    // Stored ic04/ic05 pixels were independently decoded and checked above.
    let legacy = name == "icon_16x16.png" || name == "icon_32x32.png"
    require(differences.isEmpty || (legacy && differences.count == 1
                && differences[0].offset == actual.count - 2 && differences[0].element.0 == 0),
            "Unexpected native export pixel difference: \(name)")
    if !differences.isEmpty {
        print("Native export limitation: \(name) last blue \(wanted[actual.count - 2]) -> 0; stored ARGB exact.")
    }
}
require(try Data(contentsOf: source) == sourceBytes, "Source was modified")
print("PASS: eight source-derived sizes; RGBA8 opaque PNGs; six ICO payloads; ten exact stored ICNS representations, all recognized by native roundtrip.")
print("ICNS \(icns.count) bytes; complete top-level types: \(types.joined(separator: ", "))")
for name in windowsSizes.map({ "icon_\($0).png" }) + ["windows.ico", "mac.icns"] {
    let data = try Data(contentsOf: output.appendingPathComponent(name))
    print("\(name) \(data.count) bytes SHA256 \(digest(data))")
}
print("Retained conversion inputs and decoded iconset: \(work.path)")
