package ixoroturg.cli.spi;

import ixoroturg.cli.ParserException;

public class IParserException extends ParserException{

	IParserException(String message, IParserProviderV2.Context ctx){
		super(message);
	}
}
