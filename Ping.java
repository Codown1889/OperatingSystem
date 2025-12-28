import java.math.BigInteger;

public class Ping extends UserlandProcess {
    @Override
    public void main() {
        int message = 10;
        while (true) {
            try {
                Thread.sleep(50);
                OS.sleep(50);
                int sender = OS.getPid(); //ping pid
                int target = OS.getPidByName(Pong.class.getSimpleName()); //pong pid
                System.out.println("Ping: " + sender + " -> " + target + "\twhat: " + message);
                if (target != -1) {
                    OS.sendMessage(new KernelMessage(sender, target, 1, new byte[]{(byte)message}));
                    byte[] temp = OS.waitForMessage().getData(); //wait for pong message
                    message = new BigInteger(temp).intValue();
                }
                message++; //increment message
                cooperate();
            } catch (Exception e) {}
        }
    }

    public String toString() {
        return "Ping";
    }
}