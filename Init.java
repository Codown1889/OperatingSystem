import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;

public class Init extends UserlandProcess{
    @Override
    public void main(){
        //2.1 - testing for lab 2
        lab1_2();

        //3.1 - testing for lab 3
        //lab3();

        //4.1 - testing for lab 4
        //lab4();

        //5.1 - testing for lab 5
        //lab5();

        //6.1 - testing for lab 6
        //lab6();

    }

    private void lab1_2(){
        OS.createProcess(new HelloWorld(), "realTime");
        OS.createProcess(new GoodbyeWorld(), "background");
    }

    private void lab3(){
        OS.createProcess(new HelloWorld(), "realTime");
        OS.createProcess(new GoodbyeWorld(), "background");
        try {
            System.out.print(OS.open("FFS hi")); //FakeFileSystem - hi - id 0 in VFS, 0 in FFS
            System.out.print("\t\toutput should be 0, 0 in VFS, and 0 in VFS -> FFS\n");
            System.out.print(OS.open("RD 100")); //RandomDevice - 100 - id 1 in VFS, 0 in RD
            System.out.print("\t\toutput should be 0, 1 in VFS, and 0 in VFS -> RD\n");
            System.out.print(OS.write(0, new byte[]{1,0,1,0,1,0,1,0})); //write FFS "10101010" - size 8
            System.out.print("\t\toutput should be 0, FFS write will return id\n");
            System.out.print(OS.write(1, new byte[]{0,1,0,1,0,1,0,1})); //write RD "01010101" - size 8
            System.out.print("\t\toutput should be 0, RD write will only return 0\n");

            byte[] temp1 = OS.read(0, 8); //read "10101010" from FFS - id 0
            byte[] temp2 = OS.read(1, 8); //read "01010101" from RD - id 1
            System.out.print("byte reference for FFS - id 0\t\t");
            for(int i = 0; i < 8; i++){
                System.out.print(temp1[i] + " ");
            }
            System.out.println();
            System.out.print("byte reference for RD - id 1\t\t");
            for(int i = 0; i < 8; i++){
                System.out.print(temp2[i] + " ");
            }
            System.out.println();

            OS.seek(0, 1); //switch RD and FFS position
            OS.close(0); //close RD - id 0
            OS.close(1); //close FFS - id 1
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    private void lab4(){
        OS.createProcess(new Ping(), "realTime");
        OS.createProcess(new Pong(), "realTime");
    }

    private void lab5(){
        OS.createProcess(new HelloWorld(), "realTime");
        OS.createProcess(new GoodbyeWorld(), "realTime");
        OS.allocateMemory(2 * 1024); //0 and 1
        OS.getMapping(0);
        Hardware.write(0 * 1024, (byte)200);
        System.out.println("Expected: " + (byte)200 + "\t\t Actual: " + (int)Hardware.read(0 * 1024) + "\n");

        OS.getMapping(2); //breaking code on purpose, breaks all processes until the code dies
    }

    private void lab6(){
        OS.createProcess(new HelloWorld(), "realTime");
        OS.createProcess(new GoodbyeWorld(), "background");
        OS.allocateMemory(2 * 1024);
        OS.getMapping(0);
        Hardware.write(100 * 1024, (byte)200); //100 pages, exceeds the limit, need borrow
        System.out.println("Expected: " + (byte)200 + "\t\t Actual: " + (int)Hardware.read(100 * 1024) + "\n");
    }

    public String toString(){
        return "Init";
    }
}
