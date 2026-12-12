import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

public class DrawWaystoneIcons {
    static final Path PREVIEW = Path.of("development/gate-test/icon-art-034");
    static final Path ASSETS = Path.of("src/main/resources/assets/waystones_better_ui/textures/waypoint_icons");
    static final int[] WIDTH = {0,4,6,10,8,6,6,6,6,6,6,8,8,10,10,0};
    static final String KEYS = "0123456789ABCDE";
    record Stone(String id, String colors, String rows) {}
    static final List<Stone> STONES = List.of(
        new Stone("waystone", "252531 343440 4B4C59 626470 82848C A5A5A7 C5C6C2 E0DFD3 FFFBD9 F7E6B0 9D8049", """
              1650
             275431
           1754675440
            13222110
             134321
             288381
             258381
             248391
             248491
             253431
            16455431
            23222210
           1764554630
           1321221210
            """),
        new Stone("mossy_waystone", "17231F 26372C 44513E 58654B 747B61 97987C B7B99A D3D4AB E2FF83 A5E443 57852D 79AE37 B3D44D 355921 273E20", """
              DCB0
             DBC5A1
           1CBA576AB0
            DA2221D0
             13432D
             238991
             289231
             2489A1
             D42991
             D9833D
            DA6454B1
            1D2221D0
           167B555CA0
           132D221D10
            """),
        new Stone("sandy_waystone", "512C1B 743D20 965629 B67535 D79748 EDBB64 F7D98C FFE9AA FFF5CB AD4B18 D66D1A 883A1B", """
              1761
             285631
           1865776541
            23332210
             245B41
             2596B1
             297891
             26B691
             276B51
             255541
            27666541
            23333310
           1876766651
           2333223320
            """),
        new Stone("blackstone_waystone", "100D18 1C1625 302439 44344A 5A425D 725A73 987685 432033 8A2433 D1332B FF5D2C FFAC4E", """
              0540
             143321
           0523453230
            12111100
             123211
             13A720
             129B80
             132A70
             132970
             123811
            15324321
            12111100
           0542332420
           0210110110
            """),
        new Stone("deepslate_waystone", "111A2A 1F2A3B 303D51 405369 536B80 708CA0 8CA7B7 B4CCD0 E4FCFF 96E5FF 4AAFD6 2D6387", """
              1540
             165421
           0654455430
            13222110
             123321
             1391A0
             148190
             148190
             1391A0
             13B2B1
            16554431
            13222110
           0653443530
           1321221210
            """),
        new Stone("end_stone_waystone", "413739 554B3D 746B49 988F59 BCB271 D8CF89 ECE6A5 F8F5BD FFFFD9 3E204F 6E3A88 A457BE F6A4FF", """
              2761
             286541
           1876786551
            24333221
             25A541
             279A61
             29C9A1
             29B8A1
             26A951
             256941
            28666551
            24333231
           1875664751
           2442323421
            """));

    static BufferedImage draw(Stone stone) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        String[] palette = stone.colors().split(" ");
        String[] rows = stone.rows().strip().split("\\R");
        if (rows.length != 14) throw new IllegalArgumentException(stone.id());
        for (int y = 1; y <= 14; y++) {
            String row = rows[y-1].strip();
            if (row.length() != WIDTH[y]) throw new IllegalArgumentException(stone.id() + " row " + y);
            int start = (16 - WIDTH[y]) / 2;
            for (int x = 0; x < row.length(); x++) {
                int color = Integer.parseInt(palette[KEYS.indexOf(row.charAt(x))], 16);
                image.setRGB(start+x, y, 0xFF000000 | color);
            }
        }
        return image;
    }

    public static void main(String[] args) throws Exception {
        boolean writeAssets = List.of(args).contains("--write-assets");
        Files.createDirectories(PREVIEW);
        BufferedImage sheet = new BufferedImage(6*16*12,16*12,BufferedImage.TYPE_INT_ARGB);
        int cellSide = 18;
        int zoom = 7;
        BufferedImage sample = new BufferedImage(STONES.size() * cellSide * zoom, cellSide * zoom, BufferedImage.TYPE_INT_RGB);
        var g=sample.createGraphics();
        BufferedImage smaller = new BufferedImage(6*16*8,16*8,BufferedImage.TYPE_INT_RGB);
        var small = smaller.createGraphics();
        small.setColor(new java.awt.Color(0x35383B));
        small.fillRect(0,0,smaller.getWidth(),smaller.getHeight());
        g.setColor(new java.awt.Color(0x898B05));
        g.fillRect(0,0,sample.getWidth(),sample.getHeight());
        g.scale(zoom, zoom);
        for (int i = 0; i < STONES.size(); i++) {
            Stone stone = STONES.get(i);
            BufferedImage image = draw(stone);
            var target = ASSETS.resolve(stone.id() + ".png").toFile();
            BufferedImage old = ImageIO.read(target);
            int solid = 0, changed = 0;
            g.setColor(new java.awt.Color(new int[]{0x60FF86,0x60FFC5,0x60B7FF,0x60FFF7,0xFF6096,0xFFC460}[i]));
            for(int y=0;y<16;y++) {
                for(int x=0;x<16;x++) {
                    int pixel=image.getRGB(x,y);
                    if ((pixel >>> 24) != (old.getRGB(x,y) >>> 24)) throw new IllegalStateException("silhouette at " + x + "," + y);
                    if (pixel==0) continue;
                    solid++;
                    if (pixel!=old.getRGB(x,y)) changed++;
                    g.fillRect(i * cellSide + x, y, 3, 3);
                    for(int v=0;v<12;v++) for(int u=0;u<12;u++) sheet.setRGB((i*16+x)*12+u, y*12+v,pixel);
                }
            }
            g.drawImage(image, i * cellSide + 1, 1, null);
            for (int y=0;y<12;y++) for (int x=0;x<12;x++) {
                int rgb = image.getRGB((2*x+1)*16/24,(2*y+1)*16/24);
                if(rgb!=0) {
                    small.setColor(new java.awt.Color(rgb));
                    small.fillRect((i*16+2+x)*8,(y+2)*8,8,8);
                }
            }
            System.out.println(stone.id()+" solid=" + solid + " redrawn=" + changed);
            if (writeAssets) ImageIO.write(image,"png",target);
        }
        g.dispose();
        small.dispose();
        ImageIO.write(smaller, "png", PREVIEW.resolve("twelve.png").toFile());
        ImageIO.write(sheet, "png", PREVIEW.resolve("six-stones.png").toFile());
        ImageIO.write(sample, "png", PREVIEW.resolve("underlay.png").toFile());
    }
}
