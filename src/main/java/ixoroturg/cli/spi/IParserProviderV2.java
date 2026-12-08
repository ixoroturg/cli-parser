package ixoroturg.cli.spi;

import java.lang.reflect.*;
import java.util.*;

import ixoroturg.cli.ParserProvider;
import ixoroturg.cli.annotation.*;

public class IParserProviderV2 implements ParserProvider {

	@Override
	public String getVersion() {
		return "Version 1.0.0";
	}

	@Override
	public String[] getAuthors() {
		return new String[]{"ixoroturg"};
	}

	@Override
	public <T> T parse(Class<T> clazz, String... args) {
		Context ctx = new Context<T>(clazz);

		return (T)ctx.instance;
	}
	

	static class Context<T> {
		T instance;
		Map<Character, AnnotatedElement> shortName = new HashMap<>();
		Map<String, AnnotatedElement> longName = new HashMap<>();
		AnnotatedElement[] positioned;
		
		Context(Class<T> clazz){
			try {
				instance = (T)clazz.getDeclaredConstructors()[0].newInstance();
				
				instance.getClass().getDeclaredFields();
			} catch (InstantiationException | IllegalAccessException | IllegalArgumentException
					| InvocationTargetException e) {
				// TODO: обернуть в ParserException
				e.printStackTrace();
			}
		}


		// Handler findByShortName(char ch){
		// 	return 
		// }
		
	}
	
}
