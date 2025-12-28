import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Random;

public class Kernel extends Process implements Device {
    private Scheduler scheduler; //scheduler instance
    private UserlandProcess runProcess;

    private int duration; //sleep duration
    private String type; //run type (realTime, interactive, background)

    private VirtualFileSystem vfs;

    private boolean[] memoryReference;

    public Kernel() {
        scheduler = new Scheduler();
        runProcess = new UserlandProcess();
        vfs = new VirtualFileSystem();
        memoryReference = new boolean[1000];

        Arrays.fill(memoryReference, false);

    }

    public void getMapping(int virtualPageNumber){
        while(scheduler.currentProcess == null || scheduler.currentProcess.pages[virtualPageNumber] == null) { //keeps terminating current process until mapping is found
             do { //waits for next process to load, time depends on real world device
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {}
            }while(scheduler.currentProcess == null);
            System.out.println("Seg Fault - terminate: \"" + scheduler.currentProcess + "\"");
            exit();
        }
        if(swapCheck(virtualPageNumber)) { //if page was swapped, and we have a new physical page
            try {
                switch (scheduler.currentProcess.pages[virtualPageNumber].diskPageNum) {
                    case -1:
                        byte[] data = OS.read(scheduler.currentProcess.pages[virtualPageNumber].diskPageNum, 1024);
                        OS.write(scheduler.currentProcess.pages[virtualPageNumber].physicalPageNum, data);
                        break;
                    default:
                        OS.write(scheduler.currentProcess.pages[virtualPageNumber].physicalPageNum, new byte[]{0}); //populate memory with 0
                        break;
                }
            }catch (Exception e){}
        }

        Random RD = new Random();
        int rand = RD.nextInt(2); //random between 0 & 1
        Hardware.TLB[rand][0] = virtualPageNumber; //update (randomly) one of the two TLB entries.
        Hardware.TLB[rand][1] = scheduler.currentProcess.pages[virtualPageNumber].physicalPageNum;
    }

    private boolean swapCheck(int virtualPageNumber){
        boolean isPresent = false;
        if(scheduler.currentProcess.pages[virtualPageNumber].physicalPageNum == -1) { //find one in in-use array and assign
            for(int i = 0; i < memoryReference.length; i++) {
                if(memoryReference[i] && scheduler.currentProcess.pages[i].physicalPageNum == -1){
                    isPresent = true;
                }
            }
        }
        if(isPresent) {
            scheduler.getRandomProcess(virtualPageNumber);
        }
        return isPresent;
    }

    public int allocateMemory(int size){
        int page = size / 1024;
        int start = findFreeMemoryReference(); //starting physical address of boolean reference
        int pageStart = findFreeMemoryPage(page); //starting virtual address for process page list

        if(start > -1) {
            for (int i = 0, currentReference = start; i < page; i++) {
                scheduler.currentProcess.pages[pageStart + i] = new VPM();
                scheduler.currentProcess.pages[pageStart + i].physicalPageNum = currentReference; //assign the memory reference address
                memoryReference[currentReference] = true; //set the memory reference to "in use"
                currentReference = findFreeMemoryReference();
            }
        }

        return start; //returns the start virtual address, -1 means no spaces
    }

    private int findFreeMemoryReference() { //finds empty slot of physical
        for(int i = 0; i < 1000; i++) {
            if(!memoryReference[i]){
                return i;
            }
        }
        return -1;
    }

    private int findFreeMemoryPage(int page) { //finds empty slot of virtual
        for(int i = 0; i < 100; i++) {
            for(int j = 0, count = 1; j < page; j++) {
                if (scheduler.currentProcess.pages[i + j] == null) { //make sure the space is big enough
                    count++;
                }
                if (count == page) {
                    return i;
                }
            }
        }
        return -1;
    }

    public boolean freeMemory(int pointer, int size){ //takes the virtual address and the amount to free
        int page = size / 1024;
        int physical = 0;
        for(int i = 0; i < page; i++) {
            if(scheduler.currentProcess.pages[i] != null && scheduler.currentProcess.pages[i].physicalPageNum != -1) { //skip those free slots
                physical = scheduler.currentProcess.pages[pointer + i].physicalPageNum; //gets the physical address
                scheduler.currentProcess.pages[pointer + i] = null; //clear virtual
                memoryReference[physical] = false; //clear physical reference
            }
        }
        return false;
    }

    public void sendMessage(KernelMessage km) throws IOException {
        KernelMessage msg = new KernelMessage(km); //make a copy of the original message
        msg.setSenderPid(getPid()); //populate the sender pid
        PCB target = scheduler.getPCBByPid(msg.getTargetPid()); //find target pid & PCB
        if(target != null){ //if target pid exists
            target.addMessage(msg); //add the message to target PCB
            if(target.getIsWaiting()){ //if target PCB is waiting
                scheduler.unwait(target); //removes it from waiting
            }
        }
    }

    public KernelMessage waitForMessage(){
        if(scheduler.currentProcess.hasMessage()){ //take it off of the queue and return it
            return scheduler.currentProcess.removeFirstMessage();
        }
        else{ //de-schedule ourselves and send current process to wait list.
            scheduler.currentProcess.downGrade();
            scheduler.waitCurrent();
        }
        return null; //null means no message in the current process & send to wait
    }

    public int getPid(){ //current process pid
        return scheduler.getPid();
    }

    public int getPidByName(String name){ //returns the pid of a process with that name.
        return scheduler.getPidByName(name); //-1 = process not found
    }

    @Override
    public void main() throws IOException {
        while (true){
            switch(OS.currentCall){
                case OS.callType.SwitchProcess: //switch process
                    scheduler.updateVFS(vfs); //update the scheduler's devices reference
                    scheduler.switchSchedule();
                    break;
                case OS.callType.CreateProcess: //create process
                    PCB temp = new PCB(runProcess); //create PCB with default type (interactive)
                    if(!type.isEmpty()){
                        temp.setType(type); //specify the PCB's type if there is one
                    }
                    scheduler.updateVFS(vfs); //update the scheduler's devices reference
                    scheduler.createSchedule(temp); //create this PCB
                    break;
                case OS.callType.Sleep: //sleep & awake process
                    scheduler.sleep(duration);
                    break;
            }
            scheduler.currentProcess.runTimeout(); //increment the timeout for current process
            scheduler.currentProcess.start(); //run process from the schedule
            stop(); //stop thread
        }
    }

    public void stopCurrent(){
        scheduler.currentProcess.stop();
    }

    public void exit(){
        OS.freeMemory(0, 99 * 1024); //free process's entire memory, 0 to 99
        scheduler.currentProcess = null;
        OS.switchProcess();
    }

    public void setType(String type){
        this.type = type;
    }

    public void setDuration(int duration){
        this.duration = duration;
    }

    public void setProcess(UserlandProcess up){
        runProcess = up;
    }

    public Scheduler getSchedule(){
        return scheduler;
    }

    public String toString(){
        return "Kernel";
}

    @Override
    public int open(String s) throws FileNotFoundException {
        for(int i = 0; i < scheduler.currentProcess.ids.length; i++){
            if(scheduler.currentProcess.ids[i] == -1){
                int check = vfs.open(s);
                if(check == -1){
                    return -1; //fail to in VFS open
                }
                scheduler.currentProcess.ids[i] = check; //put VFS id into PCB ids
                return check; //return VFS id
            }
        }
        return -1; //fail to find empty entry
    }

    @Override
    public void close(int id) throws IOException {
        int vfsID = scheduler.currentProcess.ids[id];
        scheduler.currentProcess.ids[vfsID] = -1;
    }

    /*  For the other methods (read, write, seek),
        we get an id from userland
        use the array in kerneland to convert that to the id that vfs expects
        then pass the call through to the vfs.
     */

    @Override
    public byte[] read(int id, int size) throws IOException, NoSuchAlgorithmException {
        int vfsID = scheduler.currentProcess.ids[id];
        return vfs.read(vfsID, size);
    }

    @Override
    public void seek(int id, int to) {
        int vfsID = scheduler.currentProcess.ids[id];
        vfs.seek(vfsID, to);
    }

    @Override
    public int write(int id, byte[] data) throws IOException {
        int vfsID = scheduler.currentProcess.ids[id];
        return vfs.write(vfsID, data);
    }

    @Override
    public String type() {
        return null;
    }
}