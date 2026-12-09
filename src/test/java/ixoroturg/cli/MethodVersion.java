package ixoroturg.cli;

import ixoroturg.cli.annotation.*;
import ixoroturg.cli.annotation.Version;

import java.nio.file.Path;
import java.util.*;

public class MethodVersion {


	@Version
	public static String version(){
		return  "my version from method";
	}
	public static void main(String[] args) {
		// Parser.parse(MethodVersion.class, "--version");
	}

	@OneOf("группа1")
	@Required
	@Min(5)
	@ShortName('k')
	@LongName("key1")
	@Description("key for testing")
	@FullDescription("Full manual for users")
	public int x;

	@Position(1)
	@Description("Type of tunneling")
	@Allow({"tun","proxy"})
	String type = "proxy";

	@Remainder
	@Description("Файлы для отправки")
	List<Path> files;
	
}
