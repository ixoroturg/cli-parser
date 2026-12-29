package ixoroturg.cli;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.*;
// import org.junit.platform.commons.*;
// import org.junit.platform.commons.annotation.*;
import ixoroturg.cli.annotation.*;

public class AppTest {
	
	@Test
	public void booleanKeysTest(){
		String[] args = new String[]{"--bool","-k", "--invert", "-p"};
		try {
			BoolTest bt = Parser.parse(BoolTest.class, args);
			assertTrue(bt.firstBool, "Первый аргумент не true");
			assertTrue(bt.secondBool, "Второй аргумент не true");
			assertTrue(bt.thirdBool, "Третий аргумент не true");
			assertTrue(!bt.revBool, "Аргумент не заревёрсился");
			assertTrue(!bt.listed, "5 Аргумент изменился");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	public static class BoolTest {
		@ShortName('b')
		@LongName("bool")
		@Required
		public boolean firstBool;

		@ShortName('k')
		@LongName("key")
		@Required
		public boolean secondBool;

		@ShortName('i')
		@LongName("invert")
		@Required
		public boolean thirdBool;

		@ShortName('p')
		@LongName("preserve")
		@Reverse
		@Required
		public boolean revBool;

		@ShortName('l')
		@LongName("list")
		public boolean listed = false;
	}
}
