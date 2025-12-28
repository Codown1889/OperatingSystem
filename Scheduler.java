import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.time.*;

public class Scheduler {
    private LinkedList<PCB> realTime; //process stack
    private LinkedList<PCB> interactive; //process stack
    private LinkedList<PCB> background; //process stack
    private LinkedList<PCB> sleepQueue;
    private LinkedList<PCB> waitMessageQueue;
    private Timer timer; //timer for interrupt
    protected PCB currentProcess; //current process, 1st in the process stack
    protected static Clock clock;

    protected VirtualFileSystem vfs;

    public Scheduler() {
        realTime = new LinkedList<>();
        interactive = new LinkedList<>();
        background = new LinkedList<>();
        sleepQueue = new LinkedList<>();
        waitMessageQueue = new LinkedList<>();
        timer = new Timer();
        clock = Clock.system(ZoneId.of("America/New_York"));

        //interrupt happens every 250 delay
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                if(currentProcess != null) {
                    currentProcess.requestStop(); //interrupt
                }
            }
        }, 250, 250);
    }

    public PCB getRandomProcess(int virtualPageNumber){ //page swap
        Object[] data; //0 = randomProcess, 1 = type of process, 2 = index in type, 3 = index in process
        do{
            data = swapPage();
        }while(data[0] == null);

        PCB randomProcess = (PCB)data[0];
        int pageID = (int)data[3];
        int diskID = randomProcess.pages[pageID].physicalPageNum;

        //write the victim page to disk
        Hardware.write(OS.swapNum, Hardware.read(diskID));

        currentProcess.pages[virtualPageNumber].physicalPageNum = diskID;
        randomProcess.pages[pageID].physicalPageNum = -1;

        switch((int)data[1]) { //remove the physical page number of the actual PCB
            case 0:
                realTime.set((int)data[2], randomProcess);
                break;
            case 1:
                interactive.set((int)data[2], randomProcess);
                break;
            case 2:
                background.set((int)data[2], randomProcess);
                break;
        }

        return randomProcess;
    }

    private Object[] swapPage(){ //randomly get a process, return if it contains a physical page number
        Random rand = new Random();
        int random = rand.nextInt(3);
        Object[] data = new Object[4];
        data[1] = random;
        PCB randomProcess = switch (random) {
            case 0 -> {
                random = rand.nextInt(realTime.size());
                yield realTime.get(random);
            }
            case 1 -> {
                random = rand.nextInt(interactive.size());
                yield interactive.get(random);
            }
            case 2 -> {
                random = rand.nextInt(background.size());
                yield background.get(random);
            }
            default -> null;
        };
        data[2] = random;
        for(int i = 0; i < randomProcess.pages.length; i++){
            if(randomProcess.pages[i].physicalPageNum != -1) {
                data[0] = randomProcess;
                data[3] = i;
                return data;
            }
        }
        return data; //0 = randomProcess, 1 = type of process, 2 = index in type, 3 = index in process
    }

    public void waitCurrent(){ //send the current process to wait list
        currentProcess.setIsWaiting(true); //change status of the PCB
        waitMessageQueue.add(currentProcess); //add to wait list
        currentProcess.exit(); //force switching the current process
    }

    public void unwait(PCB up) throws IOException { //removes process from wait
        if(waitMessageQueue.contains(up)) {
            up.setIsWaiting(false); //change status of the PCB
            waitMessageQueue.remove(up); //remove from wait list
            createSchedule(up); //throw the process back to running queues
        }
    }

    public int getPid(){ //current process pid
        return currentProcess.getPid();
    }

    public int getPidByName(String name){ //returns the pid of a PCB with that name.
        if(currentProcess.toName().equals(name)){ //check current process
            return currentProcess.getPid();
        }
        for(PCB up: realTime){
            if(up.toName().equals(name)){ //check realTime
                return up.getPid();
            }
        }
        for(PCB up: interactive){
            if(up.toName().equals(name)){ //check Interactive
                return up.getPid();
            }
        }
        for(PCB up: background){
            if(up.toName().equals(name)){ //check Background
                return up.getPid();
            }
        }
        return -1; //-1 means process not found
    }

    public PCB getPCBByPid(int pid){ //returns the PCB with that pid
        if(currentProcess.getPid() == pid){
            return currentProcess;
        }
        for(PCB up: realTime){
            if(up.getPid() == pid){
                return up;
            }
        }
        for(PCB up: interactive){
            if(up.getPid() == pid){
                return up;
            }
        }
        for(PCB up: background){
            if(up.getPid() == pid){
                return up;
            }
        }
        return null; //null means process not found
    }

    public void updateVFS(VirtualFileSystem vfs) {
        this.vfs = vfs;
    }

    public void sleep(int duration) throws IOException {
        if(currentProcess != null) { //sleep
            currentProcess.setSleep(duration, clock.millis()); //set up the sleep timer
            sleepQueue.add(currentProcess); //put the process into sleep list
        }
        switchSchedule();
        for(PCB process : sleepQueue){
            if(clock.millis() >= process.getTime() + process.getDuration()){ //awake
                createSchedule(process); //put the process back to the running list
            }
            if(process.getTimeOut() >= 5) { //upon reaching 5 timeout, downgrade the priority so others can run
                process.downGrade(); //downgrade priority & reset the timeout counter
            }
        }
    }

    public int createSchedule(PCB up) throws IOException {
        switch(up.getType()) { //put new process at the end of the stack
            case "realTime":
                realTime.add(up);
                break;
            case "interactive":
                interactive.add(up);
                break;
            case "background":
                background.add(up);
                break;
        }
        if(currentProcess == null || currentProcess.isDone()) {
            switchSchedule(); //run switch process
        }
        return up.getPid(); //1.1 - process ID number, implement in lab 2
    }

    public void switchSchedule() throws IOException {
        int[] randPool = new int[0];

        if(currentProcess != null && currentProcess.isDone()) { //when a process end, close all of its devices & free memory
            OS.freeMemory(0, 99 * 1024); //free process's entire memory, 0 to 99
            for(int i = 0; i < currentProcess.ids.length; i++) { //close devices
                if(currentProcess.ids[i] != -1) {
                    vfs.close(currentProcess.ids[i]);
                }
            }
        }

        if(realTime.isEmpty()){
            if(interactive.isEmpty()){
                if(!background.isEmpty()){ //!realTime, !interactive, background
                    randPool = new int[]{0};
                }
            }
            else{
                if(background.isEmpty()){ //!realTime, interactive, !background
                    randPool = new int[]{1, 2, 3};
                }
                else{ //!realTime, interactive, background
                    randPool = new int[]{0, 1, 2, 3};
                }
            }
        }
        else{
            if(interactive.isEmpty()){
                if(background.isEmpty()){ //realTime, !interactive, !background
                    randPool = new int[]{4, 5, 6, 7, 8, 9};
                }
                else{ //realTime, !interactive, background
                    randPool = new int[]{0, 4, 5, 6, 7, 8, 9};
                }
            }
            else{
                if(background.isEmpty()){ //realTime, interactive, !background
                    randPool = new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9};
                }
                else{ //realTime, interactive, background
                    randPool = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9};
                }
            }
        }

        Random rand = new Random();
        if(randPool.length > 0) {
            int randNum = randPool[rand.nextInt(randPool.length)];
            doSwitch(randNum);
        }
    }

    public void doSwitch(int randNum){
        switch(randNum) {
            case 0: //background
                if(currentProcess != null && !currentProcess.isDone()) { //if there are current process
                    background.add(currentProcess); //put it at the end of process stack
                }
                currentProcess = background.removeFirst(); //pull the 1st process from process stack to become new current process
                break;
            case 1, 2, 3: //interactive
                if(currentProcess != null && !currentProcess.isDone()) {
                    interactive.add(currentProcess);
                }
                currentProcess = interactive.removeFirst();
                break;
            default: //realTime
                if(currentProcess != null && !currentProcess.isDone()) {
                    realTime.add(currentProcess);
                }
                currentProcess = realTime.removeFirst();
                break;
        }
    }
}