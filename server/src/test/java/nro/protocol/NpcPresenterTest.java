package nro.protocol;

import nro.data.DataRegistry;
import nro.data.DataSnapshot;
import nro.network.Message;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class NpcPresenterTest {

    @Test
    void buildsNpcChat38NpcMenu32AndMagicTreeMinus34Correctly() throws IOException {
        NpcPresenter presenter = new NpcPresenter(new DataRegistry(DataSnapshot.empty()));

        // cmd = 38 (Controller.cs case 38)
        try (Message m38 = presenter.buildNpcChatMessage(0, "Xin chào con!", 514)) {
            assertEquals((byte) 38, m38.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m38.getData()))) {
                assertEquals(0, in.readShort());
                assertEquals("Xin chào con!", in.readUTF());
                assertEquals(514, in.readShort());
                assertEquals(0, in.available());
            }
        }

        // cmd = 32 (Controller.cs case 32)
        try (Message m32 = presenter.buildNpcMenuMessage(0, "Chọn chức năng", "Nói chuyện", "Đóng")) {
            assertEquals((byte) 32, m32.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(m32.getData()))) {
                assertEquals(0, in.readShort());
                assertEquals("Chọn chức năng", in.readUTF());
                assertEquals(2, in.readByte());
                assertEquals("Nói chuyện", in.readUTF());
                assertEquals("Đóng", in.readUTF());
                assertEquals(0, in.available());
            }
        }

        // cmd = -34 act = 0 (MagicTree load)
        try (Message mLoad = presenter.buildMagicTreeLoadMessage(84, "Đậu thần cấp 1", 348, 336, 1, 5, 5, "Đang kết hạt", 60, false)) {
            assertEquals((byte) -34, mLoad.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(mLoad.getData()))) {
                assertEquals(0, in.readByte());
                assertEquals(84, in.readShort());
                assertEquals("Đậu thần cấp 1", in.readUTF());
                assertEquals(348, in.readShort());
                assertEquals(336, in.readShort());
                assertEquals(1, in.readByte());
                assertEquals(5, in.readShort());
                assertEquals(5, in.readShort());
                assertEquals("Đang kết hạt", in.readUTF());
                assertEquals(60, in.readInt());
                int posCount = in.readByte();
                assertEquals(5, posCount);
                for (int i = 0; i < posCount; i++) {
                    in.readByte();
                    in.readByte();
                }
                assertFalse(in.readBoolean());
                assertEquals(0, in.available());
            }
        }

        // cmd = -34 act = 2 (MagicTree harvest)
        try (Message mHarvest = presenter.buildMagicTreeHarvestMessage(0, 60)) {
            assertEquals((byte) -34, mHarvest.command());
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(mHarvest.getData()))) {
                assertEquals(2, in.readByte());
                assertEquals(0, in.readShort());
                assertEquals(60, in.readInt());
                assertEquals(0, in.available());
            }
        }
    }
}
