import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class FakeFileSystem implements Device {
    private RandomAccessFile[] devices;
    private int pageNum;

    public FakeFileSystem() {
        this.devices = new RandomAccessFile[10];
    }

    public FakeFileSystem(int pageNum) {
        this.devices = new RandomAccessFile[10];
        this.pageNum = pageNum;
    }

    @Override
    public int open(String s) throws FileNotFoundException {
        if(s == null || s.isEmpty()) {
            throw new IllegalArgumentException("filename is null or empty");
        }
        int id = -1; //position that obj has been added, -1 means list full
        for(int i = 0; i < devices.length; i++) {
            if(devices[i] == null) { //finds empty spot
                devices[i] = new RandomAccessFile(s, "rws"); //add
                id = i; //set the position
                break;
            }
        }
        return id; //return the position
    }

    @Override
    public void close(int id) throws IOException {
        devices[id].close();
        devices[id] = null;
    }

    @Override
    public byte[] read(int id, int size) throws IOException, NoSuchAlgorithmException {
        byte[] bytes = new byte[size];
        SecureRandom.getInstanceStrong().nextBytes(bytes);
        return bytes;
    }

    @Override
    public void seek(int id, int to) {
        devices[id] = devices[to];
    }

    @Override
    public int write(int id, byte[] data) throws IOException {
        if(id == -1) {
            id = pageNum;
        }
        devices[id].write(data);
        return id;
    }

    public String type(){
        return "FFS";
    }
}
