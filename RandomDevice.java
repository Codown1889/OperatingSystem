import java.util.Random;

public class RandomDevice implements Device {
    private Random[] devices;

    public RandomDevice() {
        devices = new Random[10];
    }

    @Override
    public int open(String s) {
        int id = -1; //position that obj has been added, -1 means list full
        for(int i = 0; i < devices.length; i++) {
            if(devices[i] == null) {
                Random rand = new Random();
                if(s != null && !s.isEmpty()) {
                    rand.setSeed(Integer.parseInt(s)); //assume the string is the seed for random objs
                }
                devices[i] = rand; //finds an empty spot, fills in a random device
                id = i;
                break;
            }
        }
        return id; //return the position
    }

    @Override
    public void close(int id) { //null the entry
        devices[id] = null;
    }

    @Override
    public byte[] read(int id, int size) { //create or fill an array with random values.
        byte[] byteArray = new byte[size];
        devices[id].nextBytes(byteArray);
        return byteArray;
    }

    @Override
    public void seek(int id, int to) { //read random bytes but not return them
        devices[id] = devices[to];
    }

    @Override
    public int write(int id, byte[] data) { //return 0 length and do nothing
        return 0;
    }

    public String type(){
        return "RD";
    }
}
