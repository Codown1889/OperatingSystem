import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;

public class OS {
    private static Kernel kernel; //kernel instance
    protected static int swapNum; //page number to write in swap file

    public static enum callType { //enum pool
        CreateProcess, SwitchProcess, Sleep
    }
    public static callType currentCall; //current process in OS
    public static ArrayList<Object> parameters; //parameters of processes
    public static Object returnValue = 0; //return value

    public static void getMapping(int virtualPageNumber){
        kernel.getMapping(virtualPageNumber);
    }

    public static int allocateMemory(int size){ //returns the start virtual address
        if(size % 1024 == 0) {
            return kernel.allocateMemory(size);
        }
        return -1;
    }

    public static boolean freeMemory(int pointer, int size){ //takes the virtual address and the amount to free
        if(pointer % 1024 == 0 && size % 1024 == 0) {
            return kernel.freeMemory(pointer, size);
        }
        return false;
    }

    public static void sendMessage(KernelMessage km) throws IOException {
        kernel.sendMessage(km);
    }

    public static KernelMessage waitForMessage(){
        return kernel.waitForMessage();
    }

    public static int getPid(){ //returns the current process pid
        return kernel.getPid();
    }

    public static int getPidByName(String name){ //returns the pid of a process with that name.
        return kernel.getPidByName(name); //-1 = process not found
    }

    public static void sleep(int milliseconds){
        parameters = new ArrayList<>();
        parameters.add(milliseconds); //set parameter
        currentCall = callType.Sleep; //switch to current process

        kernel.setDuration(milliseconds);
        kernel.start(); //start thread
        if(kernel.getSchedule().currentProcess != null){
            kernel.stopCurrent(); //stop for next thread to run
        }
    }

    public static int createProcess(UserlandProcess up, String type){ //default interactive
        parameters = new ArrayList<>();
        parameters.add(up); //add new parameters to the parameter list
        currentCall = callType.CreateProcess; //switch to current process

        kernel.setProcess(up);
        kernel.setType(type);
        kernel.start(); //start process

        if(kernel.getSchedule().currentProcess != null){
            kernel.stopCurrent(); //1.3 - stop doesn't actually stop/ fix later
        }
        else{
            while(returnValue == null){ //sleeps until return value exists
                try{
                    Thread.sleep(10);
                }catch(InterruptedException e){
                    throw new RuntimeException(e);
                }
            }
        }

        return (int)returnValue; //return the return value
    }

    public static void startUp(UserlandProcess init, String type){
        kernel = new Kernel();
        createProcess(init, type); //create actual process
        try{
            Thread.sleep(10);
        }catch(InterruptedException e){}
        createProcess(new IdleProcess(), ""); //create idle process
        try {
            swapNum = open("FFS swap"); //create swap file, mark its index in the disk
        }catch(FileNotFoundException e){}
    }

    public static void switchProcess(){ //switching currentCall base on their type
        currentCall = callType.SwitchProcess;
        kernel.start(); //start thread
        if(kernel.getSchedule().currentProcess != null){
            kernel.stopCurrent(); // stop for next thread to run
        }
    }

    public static int open(String s) throws FileNotFoundException {
        return kernel.open(s);
    }

    public static void close(int id) throws IOException {
        kernel.close(id);
    }

    public static byte[] read(int id, int size) throws IOException, NoSuchAlgorithmException {
        return kernel.read(id, size);
    }

    public static void seek(int id, int to){
        kernel.seek(id, to);
    }

    public static int write(int id, byte[] data) throws IOException{
        return kernel.write(id, data);
    }

}