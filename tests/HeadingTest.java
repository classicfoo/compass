package com.classicfoo.compass;
public final class HeadingTest {
    public static void main(String[] args) {
        check(Heading.rounded(359.8)==0);
        check(Heading.rounded(-90)==270);
        check(Heading.direction(0).equals("N"));
        check(Heading.direction(45).equals("NE"));
        check(Heading.direction(90).equals("E"));
        check(Heading.direction(135).equals("SE"));
        check(Heading.direction(180).equals("S"));
        check(Heading.direction(225).equals("SW"));
        check(Heading.direction(270).equals("W"));
        check(Heading.direction(315).equals("NW"));
        check(Heading.direction(359).equals("N"));
        check(Heading.direction(22.49).equals("N"));
        check(Heading.direction(22.5).equals("NE"));
        check(Math.abs(Heading.smooth(359,1,0.5)) < 0.0001);
        check(Math.abs(Heading.smooth(1,359,0.5)) < 0.0001);
        System.out.println("Heading tests passed");
    }
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
}
