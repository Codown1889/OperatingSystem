import java.util.Arrays;
import java.util.LinkedList;

public class PCB extends Kernel{
    private static int nextPid;
    private int pid; //Process id
    protected UserlandProcess up;

    private String type; //type for priority, realTime, interactive, background
    private long time; //global time before sleep
    private int timeout; //current process run state, runs without sleep will increment timeout
    private int duration; //time to sleep for

    protected int[] ids; //default with -1

    protected LinkedList<KernelMessage> messageQueue;
    protected boolean isWaiting;

    protected VPM[] pages; //virtual to physical page

    public PCB(UserlandProcess up) { //creates thread, sets pid
        this.up = up;
        this.pid = nextPid;
        this.type = "interactive";

        this.ids = new int[10];
        Arrays.fill(ids, -1);

        this.messageQueue = new LinkedList<>();
        isWaiting = false;
        nextPid++;

        this.pages = new VPM[100];
        Arrays.fill(pages, null);
    }

    public void setSleep(int duration, long time) {
        this.duration = duration;
        this.time = time;
    }

    public void downGrade() {
        if(type.equals("realTime")) {
            type = "interactive";
        }
        else if(type.equals("interactive")) {
            type = "background";
        }
        timeout = 0; //reset the timeout to prevent duplicate downgrades
    }

    @Override
    public void stop() { //calls userlandprocess’ stop. Loops with Thread.sleep() until ulp.isStopped() is true.
        up.stop();
        while(!up.isStopped()){
            try{
                Thread.sleep(10);
            }catch(InterruptedException e){}
        }
    }

    public boolean isPageEmpty(){
        for(Object i: pages){
            if(i != null){
                return false;
            }
        }
        return true;
    }

    public boolean isDone() { //calls userlandprocess’ isDone()
        return up.isDone();
    }

    @Override
    public void start() { //calls userlandprocess’ start()
        up.start();
    }

    public int getPid() {
        return pid;
    }

    public boolean getIsWaiting() {
        return isWaiting;
    }

    public void setIsWaiting(boolean isWaiting) {
        this.isWaiting = isWaiting;
    }

    public String toString(){
        return "PCB - " + up.toString();
    }

    public String toName(){
        return up.getClass().getSimpleName();
    }

    public void setType(String type) {
        this.type = type;
    }

    public void runTimeout(){
        timeout++;
    }

    public int getTimeOut() {
        return timeout;
    }

    public int getDuration() {
        return this.duration;
    }

    public long getTime() {
        return this.time;
    }

    public String getType(){
        return type;
    }

    public void addMessage(KernelMessage message){
        messageQueue.add(message);
    }

    public KernelMessage removeFirstMessage(){
        return messageQueue.removeFirst();
    }

    public boolean hasMessage(){
        return !messageQueue.isEmpty();
    }
}
