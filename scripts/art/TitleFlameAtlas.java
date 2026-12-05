/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/** Mechanical integration of original generated art; JDK 17, no dependencies.
 * java -Djava.awt.headless=true scripts/art/TitleFlameAtlas.java NEW_OUTPUT_DIRECTORY
 * Never overwrites the source, existing output directory, or runtime assets.
 */
class TitleFlameAtlas {
    static final Path SOURCE = Path.of("docs/art/title-flame/generated-sheet.png");
    static final String SOURCE_SHA256 = "76c3f53b21254ea6846bbb8c137543fc7a51cc5f0a1cdcd775ac9430f1cde071";
    // Lowest near-white core pixel: alpha>=240, R>=220, G>=190, B>=230.
    // X is rounded mean of those pixels in the bottom three qualifying rows.
    // These are translations ONLY. Every frame uses the same 256px crop/scale.
    static final int[][] ROOTS = {
        {137,248}, {388,248}, {638,248}, {888,248},
        {137,497}, {388,497}, {638,496}, {889,496},
        {136,743}, {387,743}, {637,743}, {888,743},
        {136,990}, {387,990}, {638,990}, {888,990},
        {136,1239}, {388,1239}, {638,1239}, {890,1239},
        {136,1487}, {388,1487}, {638,1487}, {889,1486}
    };

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Expected a new output directory");
        Path output = Path.of(args[0]);
        require(!Files.exists(output), "Output already exists");
        byte[] bytes = Files.readAllBytes(SOURCE);
        require(digest(bytes).equals(SOURCE_SHA256), "Generated source digest changed");
        BufferedImage source = ImageIO.read(SOURCE.toFile());
        require(source.getWidth() == 1024 && source.getHeight() == 1536, "Source geometry");
        require(!source.isAlphaPremultiplied(), "Straight alpha required");
        StringBuilder anchors = new StringBuilder("frame\troot_x\troot_y\tcrop_x\tcrop_y\tcrop_width\tcrop_height\n");
        for (int i = 0; i < 24; i++) {
            verifyRoot(source, i);
            anchors.append(i).append('\t').append(ROOTS[i][0]).append('\t').append(ROOTS[i][1])
                .append('\t').append(ROOTS[i][0]-128).append('\t').append(ROOTS[i][1]-230)
                .append("\t256\t256\n");
        }
        // Almost invisible alpha1..15 fringe and its purple hidden RGB are removed.
        // Preserve every sampled source RGBA value with alpha>=16, with no recolor,
        // interpolation, matte, generated pixels, or per-frame bbox fitting.
        for (int y=0; y<1536; y++) for (int x=0; x<1024; x++)
            if ((source.getRGB(x,y) >>> 24) < 16) source.setRGB(x,y,0);
        BufferedImage shortAtlas = pack(source,47,256);
        BufferedImage tallAtlas = pack(source,61,512);
        Files.createDirectory(output);
        write(shortAtlas, output.resolve("fireball-short.png"));
        write(tallAtlas, output.resolve("fireball-tall.png"));
        Files.writeString(output.resolve("source-anchors.tsv"), anchors);
        write(contact(shortAtlas,tallAtlas), output.resolve("contact-sheet.png"));
        BufferedImage banners = ImageIO.read(Path.of("core/src/main/assets/interfaces/banners.png").toFile());
        Files.writeString(output.resolve("preview.html"), preview(shortAtlas,tallAtlas,banners));
        System.out.println("Source SHA256 " + SOURCE_SHA256);
        for (String name : new String[]{"fireball-short.png","fireball-tall.png"})
            System.out.println(name + " SHA256 " + digest(Files.readAllBytes(output.resolve(name))));
        System.out.println("PASS: 24 root-aligned frames at identical scale; outputs in " + output);
    }

    static void verifyRoot(BufferedImage source, int i) {
        int left=i%4*256, top=i/4*256, bottom=-1;
        for (int y=top; y<top+256; y++) for (int x=left; x<left+256; x++)
            if (core(source.getRGB(x,y))) bottom=Math.max(bottom,y);
        long sum=0; int count=0;
        for (int y=bottom-2; y<=bottom; y++) for (int x=left; x<left+256; x++)
            if (core(source.getRGB(x,y))) { sum+=x; count++; }
        require(count>0 && Math.round((double)sum/count)==ROOTS[i][0] && bottom==ROOTS[i][1],
                "Root evidence changed in frame " + i);
    }

    static boolean core(int p) {
        return (p>>>24)>=240 && (p>>>16&255)>=220 && (p>>>8&255)>=190 && (p&255)>=230;
    }

    static BufferedImage pack(BufferedImage source, int cell, int height) {
        BufferedImage result = blank(256,height);
        int columns=256/cell;
        // Minimum landscape Title places the61cell at y=-24.5. A common34px
        // active square keeps every spark visible while retaining the root54.
        int active=cell==61?34:47, offsetX=cell==61?13:0, offsetY=cell==61?24:0;
        for (int i=0; i<24; i++) {
            int x0=ROOTS[i][0]-128, y0=ROOTS[i][1]-230;
            require(x0>=0 && y0>=0 && x0+256<=1024 && y0+256<=1536, "Source crop overflow");
            // Guard against clipping and accidental inclusion of neighboring cells.
            for (int edge=0; edge<256; edge++) {
                require((source.getRGB(x0+edge,y0)>>>24)==0
                        && (source.getRGB(x0+edge,y0+255)>>>24)==0
                        && (source.getRGB(x0,y0+edge)>>>24)==0
                        && (source.getRGB(x0+255,y0+edge)>>>24)==0, "Crop edge occupied in " + i);
            }
            for (int y=0; y<active; y++) for (int x=0; x<active; x++) {
                int sx=x0+(int)((x+.5)*256/active), sy=y0+(int)((y+.5)*256/active);
                result.setRGB(i%columns*cell+offsetX+x,i/columns*cell+offsetY+y,source.getRGB(sx,sy));
            }
        }
        return result;
    }

    static BufferedImage contact(BufferedImage small, BufferedImage tall) {
        BufferedImage result=blank(6*65,4*65*2);
        for (int y=0; y<result.getHeight(); y++) for (int x=0; x<result.getWidth(); x++)
            result.setRGB(x,y,0xff17121b);
        for (int kind=0; kind<2; kind++) for (int i=0; i<24; i++) {
            int cell=kind==0?47:61;
            BufferedImage atlas=kind==0?small:tall;
            for (int y=0; y<cell; y++) for (int x=0; x<cell; x++) {
                int pixel=atlas.getRGB(i%(256/cell)*cell+x,i/(256/cell)*cell+y);
                result.setRGB(i%6*65+(65-cell)/2+x,kind*260+i/6*65+(65-cell)/2+y,over(pixel,0xff17121b));
            }
        }
        return result;
    }

    static int over(int p, int background) {
        int a=p>>>24, result=0xff000000;
        for (int shift : new int[]{16,8,0})
            result |= (((p>>>shift&255)*a+(background>>>shift&255)*(255-a)+127)/255)<<shift;
        return result;
    }

    static String preview(BufferedImage small, BufferedImage tall, BufferedImage banners) throws Exception {
        // Self-contained file:// preview; actual packed pixels, native title coordinates.
        // Deterministic capture: preview.html?frame=0 (or any integer0..23) pauses.
        return """
<!doctype html><html lang="en"><meta charset="utf-8"><title>Title soul flame — packed sprite preview</title>
<style>body{background:#17121b;color:#ddd;font:16px system-ui;margin:24px}canvas{image-rendering:pixelated;display:block;background:#211b18;margin:12px 0;max-width:100%%}label{margin-right:20px} .row{display:flex;gap:24px;flex-wrap:wrap;align-items:flex-start}p{max-width:900px}</style>
<h1>Title soul flame</h1><p>Actual packed RGBA sprites at 24 fps. Right flame mirrors with a 12-frame offset. Title crops and flame anchors match TitleScene/WelcomeScene; this flat dark background is a diagnostic composite, not a game screenshot. No synthetic motion or interpolation.</p>
<label><input id="play" type="checkbox" checked>Play</label><label>Frame <input id="frame" type="range" min="0" max="23" value="0"><output id="number">0</output></label>
<p>47 px / 61 px, native and 4× nearest display</p><div class="row"><canvas id="small" width="47" height="47"></canvas><canvas id="large" width="188" height="188"></canvas><canvas id="tall" width="61" height="61"></canvas><canvas id="talllarge" width="244" height="244"></canvas></div>
<p>Portrait title at native and 3× display</p><canvas id="portrait" width="159" height="120"></canvas><canvas id="portraitlarge" width="477" height="360"></canvas>
<p>Minimum landscape Title viewport (480×320 framebuffer / 240×160 logical, title y=1.5, flame cell y=-24.5). No added title padding; menu area intentionally blank.</p><canvas id="minimumlandscape" width="480" height="320"></canvas>
<p>Landscape title at native and 3× display</p><canvas id="landscape" width="260" height="97"></canvas><canvas id="landscapelarge" width="780" height="291"></canvas>
<script>
const paths=['%s','%s','%s'];
const imgs=paths.map(src=>{const im=new Image();im.src=src;return im});
const play=document.querySelector('#play'),slider=document.querySelector('#frame'),number=document.querySelector('#number');
const fixed=new URLSearchParams(location.search).get('frame');if(fixed!==null){slider.value=((Number(fixed)%%24)+24)%%24;play.checked=false;}
let epoch=performance.now(),start=Number(slider.value);
function sprite(ctx,atlas,cell,frame,x,y,flip=false){ctx.save();ctx.translate(x+(flip?cell:0),y);if(flip)ctx.scale(-1,1);const cols=Math.floor(256/cell);ctx.drawImage(atlas,(frame%%cols)*cell,Math.floor(frame/cols)*cell,cell,cell,0,0,cell,cell);ctx.restore();}
function context(id){const c=document.getElementById(id),g=c.getContext('2d');g.setTransform(1,0,0,1,0,0);g.imageSmoothingEnabled=false;g.clearRect(0,0,c.width,c.height);return g;}
function render(frame){number.value=frame;slider.value=frame;for(const [id,index,cell,scale] of [['small',0,47,1],['large',0,47,4],['tall',1,61,1],['talllarge',1,61,4]]){const g=context(id);g.scale(scale,scale);sprite(g,imgs[index],cell,frame,0,0);}
{const g=context('minimumlandscape');g.scale(2,2);g.drawImage(imgs[2],0,100,240,57,0,1.5,240,57);sprite(g,imgs[1],61,frame,-.5,-24.5);sprite(g,imgs[1],61,(frame+12)%%24,179.5,-24.5,true);}
for(const [id,land,scale] of [['portrait',false,1],['portraitlarge',false,3],['landscape',true,1],['landscapelarge',true,3]]){const g=context(id);g.scale(scale,scale);const cell=land?61:47,w=land?240:139,h=land?57:100,y=land?30:10,anchorY=land?35:70,anchorX=land?30:16;g.drawImage(imgs[2],0,land?100:0,w,h,10,y,w,h);sprite(g,imgs[land?1:0],cell,frame,Math.floor(10+anchorX-cell/2),y+anchorY-cell);sprite(g,imgs[land?1:0],cell,(frame+12)%%24,Math.floor(10+w-anchorX-cell/2),y+anchorY-cell,true);}}
slider.oninput=()=>{play.checked=false;render(Number(slider.value));};play.onchange=()=>{epoch=performance.now();start=Number(slider.value);};
Promise.all(imgs.map(im=>im.decode())).then(()=>{render(start);document.body.dataset.ready='true';function tick(now){if(play.checked)render((start+Math.floor((now-epoch)*24/1000))%%24);requestAnimationFrame(tick);}requestAnimationFrame(tick);});
</script></html>
""".formatted(data(small),data(tall),data(banners));
    }

    static String data(BufferedImage image) throws Exception {
        java.io.ByteArrayOutputStream output=new java.io.ByteArrayOutputStream();
        require(ImageIO.write(image,"png",output),"PNG encoder unavailable");
        return "data:image/png;base64,"+Base64.getEncoder().encodeToString(output.toByteArray());
    }
    static BufferedImage blank(int width, int height) { return new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB); }
    static String digest(byte[] bytes) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
    static void write(BufferedImage image, Path path) throws Exception {
        require(ImageIO.write(image,"png",path.toFile()),"PNG encoder unavailable");
        byte[] bytes=Files.readAllBytes(path);
        require(bytes[24]==8 && bytes[25]==6 && bytes[28]==0,"Expected noninterlaced RGBA8");
        BufferedImage decoded=ImageIO.read(path.toFile());
        for (int y=0;y<image.getHeight();y++) for (int x=0;x<image.getWidth();x++)
            require(image.getRGB(x,y)==decoded.getRGB(x,y),"PNG RGBA roundtrip changed");
    }
    static void require(boolean condition, String message) { if(!condition)throw new IllegalStateException(message); }
}
