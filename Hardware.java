public class Hardware {
    public static int [][] TLB = new int[2][2];;
    private static byte[] physicalMemory = new byte[1048576];

    private static int addressCalculation(int address){
        int pageNum = address / 1024;
        int pageOffset = address % 1024;
        int physicalPage = -1; //default
        for(int i = 0; i < 2; i++){
            if(TLB[0][i] == pageNum){ //use virtual page number from TLB as reference
                physicalPage = TLB[1][i]; //get physical page number from TLB
            }
        }
        if(pageNum >= 100){
            physicalPage = 10;
        }
        return physicalPage * 1024 + pageOffset; //calculate the actual address
    }

    public static byte read(int address){
        return physicalMemory[addressCalculation(address)]; //return the value
    }

    public static void write(int address, byte value){
        physicalMemory[addressCalculation(address)] = value;
    }

}
