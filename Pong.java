import java.math.BigInteger;

public class Pong extends UserlandProcess{
    @Override
    public void main() {
        int message = 10;
        while(true) {
            try {
                Thread.sleep(50);
                OS.sleep(50);
                int sender = OS.getPid(); //pong pid
                int target = OS.getPidByName(Ping.class.getSimpleName()); //ping pid
                System.out.println("Pong: " + sender + " -> " + target + "\twhat: " + message);
                if (target != -1) {
                    OS.sendMessage(new KernelMessage(sender, target, 1, new byte[]{(byte)message}));
                    byte[] temp = OS.waitForMessage().getData(); //wait for ping message
                    message = new BigInteger(temp).intValue();
                }
                message++; //increment message
                cooperate();
            } catch (Exception e) {}
        }
    }

    public String toString(){
        return "Pong";
    }
}
