package ixoroturg.cli.spi;

import ixoroturg.cli.CliParserException;

public class IParserException extends CliParserException{

	IParserException(String message, IParserProviderV2.Context ctx){
		super(message);
	}
}
