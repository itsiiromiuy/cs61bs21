/** Class that prints the Collatz sequence starting from a given number.
 *  @author yui morii
 */
public class Collatz {

    /** Buggy implementation of nextNumber! */
    public static int nextNumber(int n) {
        /**return the next number in the collatz sequence.
         * so if n is eveen, return n/2, and if n is odd, return 3n + 1
         * for example, if n is 5, should return 3*5+1 = 16, and if n is 16, should return 16/2 = 8
         */
        if(n%2 ==0){
            return n/2;
        }else{
            return 3*n+1;
        }
    }

    public static void main(String[] args) {
        int n = 5;
        System.out.print(n + " ");
        while (n != 1) {
            n = nextNumber(n);
            System.out.print(n + " ");
        }
        System.out.println();
    }
}

