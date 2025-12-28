import java.io.IOException;
import java.util.*;
import java.util.concurrent.Semaphore;

public abstract class Process implements Runnable {
    public boolean control;//quantum for controlling threads stop
    public Semaphore sm;
    public Thread thread;

    public Process(){
        control = true;
        sm = new Semaphore(0);
        thread = new Thread(this);
        thread.start(); //start thread
    }

    public void requestStop(){
        control = false;
    } //request stop on current thread

    public abstract void main() throws IOException; //abstract method, will be Userland Process's body

    public boolean isStopped(){
        return sm.availablePermits() == 0;
    } //check if the current thread is stopped

    public boolean isDone(){
        return !thread.isAlive();
    } //check if the current thread finished

    public synchronized void start(){ //start the thread
        sm.release(); //increment available permits by 1
    }

    public void stop(){
        try{
            sm.acquire(); //stop by wipe all available permit slots
        }catch(InterruptedException e){
            throw new RuntimeException(e);
        }
    }

    public void run(){ //run the program, reduce the available permits by 1 & calls main()
        try{
            sm.acquire(); //decrement available permits
        }catch(InterruptedException e){
            throw new RuntimeException(e);
        }
        try {
            main(); //calls main()
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void cooperate(){ //request stop on the current thread, then switch to new thread
        if(!control){
            control = true;
            OS.switchProcess(); //switching to new thread
        }
    }
}