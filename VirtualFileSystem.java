import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.NoSuchElementException;

public class VirtualFileSystem implements Device {
    private Combinator[] devices;

    private class Combinator {
        protected Device device = null;
        protected int id = -1; //default by -1

        public Combinator() {}

        public Combinator(Device device, int id) {
            this.device = device;
            this.id = id;
        }
    }

    public VirtualFileSystem() {
        devices = new Combinator[10];
    }

    //helper method for open, add devices into array
    public int addDevice(String deviceName, String deviceInput) throws FileNotFoundException {
        for(int i = 0; i < devices.length; i++){
            if (devices[i] == null){
                switch(deviceName){
                    case "RD": //Random Device
                        devices[i] = new Combinator(new RandomDevice(), i);
                        break;
                    case "FFS": //Fake File System
                        devices[i] = new Combinator(new FakeFileSystem(), i);
                        break;
                    default:
                        throw new NoSuchElementException(deviceName + " not valid");
                }
                return devices[i].device.open(deviceInput); //calls device's actual children methods
            }
        }
        throw new IndexOutOfBoundsException("device array is full");
    }

    @Override
    public int open(String s) throws FileNotFoundException {
        String deviceName = ""; //first half of S, separate by space
        int stop = 0; //space position reference
        for(int i = 0; i < s.length(); i++) { //separate first half and second half
            if(s.charAt(i) != ' ') {
                deviceName += s.charAt(i);
            }
            else{
                stop = i+1; //space position
                break;
            }
        }
        String deviceInput = s.substring(stop); //seconds half of s
        return addDevice(deviceName, deviceInput); //calls helper method
    }

    @Override
    public void close(int id) throws IOException {
        for(int i = 0; i < devices.length; i++) {
            if(devices[i].id == id) {
                devices[i].device.close(id); //close the device
                devices[i] = null; //clear the position
            }
        }
    }

    @Override
    public byte[] read(int id, int size) throws IOException, NoSuchAlgorithmException {
        for(int i = 0; i < devices.length; i++) {
            if(devices[i].id == id) {
                return devices[i].device.read(devices[i].id, size); //runs correct children method
            }
        }
        throw new FileNotFoundException("Device #" + id + " not found"); //throw exception when can't find device
    }

    @Override
    public void seek(int id, int to) {
        for(int i = 0; i < devices.length; i++) {
            if(devices[i] != null && devices[i].id == id) {
                devices[i].device.seek(devices[i].id, to); //calls correct children method
            }
        }
    }

    @Override
    public int write(int id, byte[] data) throws IOException {
        for (Combinator device : devices) {
            if (device.id == id) {
                return device.device.write(device.id, data); //calls correct children method
            }
        }
        throw new FileNotFoundException("Device #" + id + " not found"); //throw exception when can't find device
    }

    @Override
    public String type() {
        return "VFS";
    }
}
