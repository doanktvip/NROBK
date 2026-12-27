package nro.protocol;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.data.model.BgItemTemplate;
import nro.network.Message;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class GameDataPresenterTest {

    @TempDir
    Path tempDataDir;

    @Test
    void buildsTileSetInfoSmallVersionBgItemVersionAndDataItemBg() throws IOException {
        Path tileSetFile = tempDataDir.resolve("map/tile_set_info");
        Files.createDirectories(tileSetFile.getParent());
        byte[] rawTileSet = new byte[]{1, 2, 3, 4, 5};
        Files.write(tileSetFile, rawTileSet);

        BgItemTemplate bg2 = new BgItemTemplate(2, 200, 3, 10, -5);
        BgItemTemplate bg1 = new BgItemTemplate(1, 100, 1, 0, 12);
        DataSnapshot snap = DataSnapshot.assemble(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(bg2, bg1),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()
        );
        DataRegistry registry = new DataRegistry(snap);
        GameDataPresenter presenter = new GameDataPresenter(registry, new ItemDataPresenter(registry), tempDataDir);

        // -82 tile_set_info
        try (Message m82 = presenter.buildTileSetInfoMessage()) {
            assertNotNull(m82);
            assertEquals((byte) -82, m82.command());
            assertArrayEquals(rawTileSet, m82.getData());
        }

        // -77 smallVersion (32767 zeros)
        try (Message m77 = presenter.buildSmallVersionMessage()) {
            assertNotNull(m77);
            assertEquals((byte) -77, m77.command());
            byte[] data = m77.getData();
            assertEquals(2 + 32_767, data.length);
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
                assertEquals(32_767, in.readShort());
                assertEquals(0, in.readByte());
            }
        }

        // -93 bgItemVersion (sorted by id: 1, 2)
        try (Message m93 = presenter.buildBgItemVersionMessage()) {
            assertNotNull(m93);
            assertEquals((byte) -93, m93.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m93.getData()))) {
                assertEquals(2, in.readShort());
                assertEquals(1, in.readByte());
                assertEquals(2, in.readByte());
                assertEquals(0, in.available());
            }
        }

        // -31 dataItemBG
        try (Message m31 = presenter.buildDataItemBGMessage()) {
            assertNotNull(m31);
            assertEquals((byte) -31, m31.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m31.getData()))) {
                assertEquals(2, in.readShort());
                assertEquals(100, in.readShort());
                assertEquals(1, in.readByte());
                assertEquals(0, in.readShort());
                assertEquals(12, in.readShort());
                assertEquals(0, in.readByte());

                assertEquals(200, in.readShort());
                assertEquals(3, in.readByte());
                assertEquals(10, in.readShort());
                assertEquals(-5, in.readShort());
                assertEquals(0, in.readByte());
                assertEquals(0, in.available());
            }
        }
    }

    @Test
    void buildsMobAssetAndIconWithZoomFallbackAndSkipsMissingIcon() throws IOException {
        Path mobX2 = tempDataDir.resolve("mob/x2/7");
        Files.createDirectories(mobX2.getParent());
        byte[] mobPayload = new byte[]{9, 8, 7, 6};
        Files.write(mobX2, mobPayload);

        Path iconX4 = tempDataDir.resolve("icon/x4/555.png");
        Files.createDirectories(iconX4.getParent());
        byte[] pngPayload = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};
        Files.write(iconX4, pngPayload);

        DataRegistry registry = new DataRegistry(DataSnapshot.empty());
        GameDataPresenter presenter = new GameDataPresenter(registry, new ItemDataPresenter(registry), tempDataDir);

        // cmd = 11 mob asset (requested zoom=3, falls back to x2)
        try (Message m11 = presenter.buildMobTemplateMessage((byte) 3, 7)) {
            assertNotNull(m11);
            assertEquals((byte) 11, m11.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m11.getData()))) {
                assertEquals(7, in.readByte());
                byte[] rest = in.readAllBytes();
                assertArrayEquals(mobPayload, rest);
            }
        }

        // cmd = -67 icon (requested zoom=1, falls back to x4)
        try (Message m67 = presenter.buildIconMessage((byte) 1, 555)) {
            assertNotNull(m67);
            assertEquals((byte) -67, m67.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m67.getData()))) {
                assertEquals(555, in.readInt());
                assertEquals(pngPayload.length, in.readInt());
                assertArrayEquals(pngPayload, in.readAllBytes());
            }
        }

        // Missing icon returns null (never sends 0-byte payload)
        assertNull(presenter.buildIconMessage((byte) 2, 99999));
    }
}
