import java.io.File;

public class Hello {
    public static void main(String[] args) {
        System.out.println("Hello from the phone");
        System.out.println("uid = " + android.os.Process.myUid() + " (2000 means shell)");
        File uhid = new File("/dev/uhid");
        System.out.println("/dev/uhid exists=" + uhid.exists() + " writable=" + uhid.canWrite());
    }
}