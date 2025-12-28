public class HelloWorld extends UserlandProcess{
    @Override
    public void main(){
        while(true){ //Stimulated infinite loop
            try{
                Thread.sleep(50); //pre sleeping to prevent enormous amount of prints before sleep() executes
            }catch(InterruptedException e){}
            System.out.println("Hello World------------");
            cooperate(); //switch to "HelloWorld" process
            OS.sleep(50); //sleep for 500 ms, currently not working
        }
    }

    public String toString(){
        return "HelloWorld";
    }
}