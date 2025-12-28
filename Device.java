import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;

public interface Device {

    int open(String s) throws FileNotFoundException;

    void close(int id) throws IOException;

    byte[] read(int id, int size) throws IOException, NoSuchAlgorithmException;

    void seek(int id, int to);

    int write(int id, byte[] data) throws IOException;

    /*  RD = RandomDevice
        FFS = FakeFileSystem
        VFS = VirtualFileSystem
        null = not suppose to appear (kernel)
     */
    String type();
}