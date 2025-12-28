public class KernelMessage {
    private int senderPid;
    private int targetPid;
    private int messageType; //1 = integer, 2 = string
    private byte[] data;

    public KernelMessage(int senderPid, int targetPid, int messageType, byte[] data) {
        this.senderPid = senderPid;
        this.targetPid = targetPid;
        this.messageType = messageType;
        this.data = data;
    }

    public KernelMessage(KernelMessage km) { //copy constructor
        this.senderPid = km.senderPid;
        this.targetPid = km.targetPid;
        this.messageType = km.messageType;
        this.data = km.data;
    }

    public int getSenderPid() {
        return senderPid;
    }

    public void setSenderPid(int senderPid) {
        this.senderPid = senderPid;
    }

    public int getTargetPid() {
        return targetPid;
    }

    public void setTargetPid(int targetPid) {
        this.targetPid = targetPid;
    }

    public int getMessageType() {
        return messageType;
    }

    public void setMessageType(int messageType) {
        this.messageType = messageType;
    }

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }

    public String toString() {
        return "message";
    }

}
