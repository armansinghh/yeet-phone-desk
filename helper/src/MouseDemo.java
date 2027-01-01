import android.system.Os;
import android.system.OsConstants;

import java.io.FileDescriptor;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class MouseDemo {
    private static final int UHID_DESTROY = 1;
    private static final int UHID_CREATE2 = 11;
    private static final int UHID_INPUT2 = 12;
    private static final int BUS_VIRTUAL = 6;

    // Describes our fake mouse: 3 buttons, then X, Y and wheel movement (1 byte each)
    private static final byte[] DESCRIPTOR = {
        0x05, 0x01, 0x09, 0x02, (byte) 0xA1, 0x01, 0x09, 0x01, (byte) 0xA1, 0x00,
        0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01,
        (byte) 0x95, 0x03, 0x75, 0x01, (byte) 0x81, 0x02,
        (byte) 0x95, 0x01, 0x75, 0x05, (byte) 0x81, 0x01,
        0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38,
        0x15, (byte) 0x81, 0x25, 0x7F, 0x75, 0x08, (byte) 0x95, 0x03, (byte) 0x81, 0x06,
        (byte) 0xC0, (byte) 0xC0
    };

    private static FileDescriptor fd;

    private static void write(ByteBuffer b) throws Exception {
        byte[] data = b.array();
        Os.write(fd, data, 0, data.length);
    }

    private static void create() throws Exception {
        ByteBuffer b = ByteBuffer.allocate(280 + DESCRIPTOR.length).order(ByteOrder.nativeOrder());
        b.putInt(UHID_CREATE2);
        b.put("Yeet Virtual Mouse".getBytes(StandardCharsets.UTF_8)); // name field
        b.position(4 + 128 + 64 + 64);      // skip the rest of name, phys and uniq
        b.putShort((short) DESCRIPTOR.length);
        b.putShort((short) BUS_VIRTUAL);
        b.putInt(0x1234);                   // vendor id (made up)
        b.putInt(0x5678);                   // product id (made up)
        b.putInt(1);                        // version
        b.putInt(0);                        // country
        b.put(DESCRIPTOR);
        write(b);
    }

    private static void report(int buttons, int dx, int dy, int wheel) throws Exception {
        ByteBuffer b = ByteBuffer.allocate(6 + 4).order(ByteOrder.nativeOrder());
        b.putInt(UHID_INPUT2);
        b.putShort((short) 4);
        b.put((byte) buttons);
        b.put((byte) dx);
        b.put((byte) dy);
        b.put((byte) wheel);
        write(b);
    }

    private static void move(int dx, int dy) throws Exception {
        while (dx != 0 || dy != 0) {
            int sx = Math.max(-5, Math.min(5, dx));
            int sy = Math.max(-5, Math.min(5, dy));
            report(0, sx, sy, 0);
            dx -= sx;
            dy -= sy;
            Thread.sleep(8);
        }
    }

    public static void main(String[] args) throws Exception {
        fd = Os.open("/dev/uhid", OsConstants.O_RDWR, 0);
        create();
        System.out.println("Virtual mouse created. Waiting for Android to notice it...");
        Thread.sleep(1000);
        for (int i = 0; i < 2; i++) {
            move(300, 0);
            move(0, 300);
            move(-300, 0);
            move(0, -300);
        }
        ByteBuffer d = ByteBuffer.allocate(4).order(ByteOrder.nativeOrder());
        d.putInt(UHID_DESTROY);
        write(d);
        Os.close(fd);
        System.out.println("Done.");
    }
}