package ixoroturg.cli.spi;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

import ixoroturg.cli.annotation.*;
import ixoroturg.util.Pointer;
import ixoroturg.cli.*;

public class IParserProviderV2 implements ParserProvider {

	@Override
	public String getVersion() {
		return "1.0.0";
	}

	@Override
	public String[] getAuthors() {
		return new String[]{"ixoroturg"};
	}

	@Override
	public <T> T parse(Class<T> clazz, String... args) throws ReflectionException, PositionException {
		Context<T> ctx = new Context<T>(clazz, args);
		for(String arg: ctx){
			if("--".equals(arg)){
				processAfterSlash(ctx);
			} else if (arg.startsWith("--")){
				String name = arg.substring(2);
				ctx.elem = ctx.longName.get(name);
				processArgument(ctx);
			} else if(arg.startsWith("-")){
				processMultipleKeys(ctx);
			} else {
				ctx.nextPositioned();
				processArgument(ctx);
			}
		}
		// for(int i = 0; i < args.length; i++){
		// 	ctx.arg = 
		// }
		return (T)ctx.instance;
	}
	
	<T> void processMultipleKeys(Context<T> ctx) {
		ctx.startMultipleKeys();
		while(ctx.hasNextMultipleKey()){
			char ch = ctx.getNextMultipleKey();
			String arg = ctx.next();
			AnnotatedElement elem = ctx.shortName.get(ch);
			ctx.elem = elem;
			processArgument(ctx);
		}
	}
	
	void processArgument(Context ctx){
		try{
			Class<?> type = null;
			if(ctx.elem instanceof Field f){
				type = f.getType();
			} else if(ctx.elem instanceof Method m){
				type = m.getParameters()[0].getType();
			}
			Handlers.map.get(type).handle(ctx);
		}catch(Exception e){
			// TODO:
		}
	}
	
	void processAfterSlash(Context ctx){
		String[] last = Arrays.copyOfRange(ctx.args, ctx.pointer+1, ctx.args.length);
	}
	
	static class Context<T> implements Iterable<String>, Iterator<String>{
		T instance;
		Class<T> clazz;
		String[] args;
		String arg;
		int pointer = 0;
		String multipleKeys;
		int multipleKeysPos = 0;
		Map<Character, AnnotatedElement> shortName = new HashMap<>();
		Map<String, AnnotatedElement> longName = new HashMap<>();
		Map<AnnotatedElement, Set<String>> allowed = new HashMap<>();
		AnnotatedElement[] positioned;
		int posPointer = 0;
		AnnotatedElement elem;
		Object parsedObject;
		String[] splitted;
		Map<String, AnnotatedElement> group = new HashMap<>();

		@SuppressWarnings("unchecked")
		Context(Class<T> clazz, String[] args) throws ReflectionException, PositionException{
			try {
				instance = (T)clazz.getDeclaredConstructors()[0].newInstance();
				this.clazz = clazz;
				this.args = args;
				AnnotatedElement[] fields = (AnnotatedElement[]) clazz.getDeclaredFields();
				AnnotatedElement[] methods = (AnnotatedElement[]) clazz.getDeclaredMethods();
				Pointer<Integer> p = new Pointer<>(0);
				for(int i = 0; i < fields.length + methods.length; i++){
					AnnotatedElement elem = i < fields.length ? (AnnotatedElement)fields[i] : (AnnotatedElement)methods[i];
					if(elem.isAnnotationPresent(Position.class)){
						p.value++;
					}
					if(elem.isAnnotationPresent(ShortName.class)){
						ShortName sn = elem.getAnnotation(ShortName.class);
						shortName.put(sn.value(), elem);
					}
					if(elem.isAnnotationPresent(LongName.class)){
						LongName ln = elem.getAnnotation(LongName.class);
						longName.put(ln.value(), elem);
					}
					if(elem.isAnnotationPresent(Allow.class)){
						Allow allow = elem.getAnnotation(Allow.class);
						allowed.put(elem, Set.of(allow.value()));
					}
				}
				// Stream.concat(Arrays.stream(fields), Arrays.stream(methods))
				// 	.forEach(elem -> {
				// 	});
				positioned = new AnnotatedElement[p.value];
				for(int i = 0; i < fields.length + methods.length; i++){
					AnnotatedElement elem = i < fields.length ? (AnnotatedElement)fields[i] : (AnnotatedElement)methods[i];
					if(!elem.isAnnotationPresent(Position.class)){
						continue;
					}
					Position position = elem.getAnnotation(Position.class);
					int pos = position.value();
					if(pos < 0){
						throw new PositionException("Position cannot be negative");
					} else if (pos > positioned.length){
						throw new PositionException("Position cannot be greater than total amount of position arguments minus one");
					}
					positioned[pos] = elem;
				}
			} catch (InstantiationException | IllegalAccessException | IllegalArgumentException
					| InvocationTargetException e) {
				throw new ReflectionException(e);
			}
		}

		String[] split() throws ReflectionException{
			if(!elem.isAnnotationPresent(Delimeter.class)){
				throw new ReflectionException("Array or Collection options must have "+Delimeter.class.getName()+" annotation");
			}
			String delimeter = elem.getAnnotation(Delimeter.class).value();
			splitted = arg.split(delimeter);
			return splitted;
		}

		void startMultipleKeys(){
			multipleKeys = args[pointer++];
			//
			// for(int i = 1; i < multipleKeys.length(); i++){
			// 	char ch = multipleKeys.charAt(i);
			// 	AnnotatedElement elem = shortName.get(ch);
			// }
			//
			multipleKeysPos = 1;
		}

		AnnotatedElement nextPositioned() throws PositionException {
			if(posPointer >= positioned.length){
				throw new PositionException("Position is out of bounds");
			}
				AnnotatedElement elem = positioned[posPointer++];
				
			this.elem = elem;
			return elem;
		}
		boolean hasNextMultipleKey(){
			return multipleKeysPos < multipleKeys.length();
		}
		char getNextMultipleKey(){
			char ch = multipleKeys.charAt(multipleKeysPos++);
			return ch;
		}
		public boolean hasNext(){
			return pointer < args.length;
		}
		public String next(){
			arg  = args[pointer++];
			return arg;
		}

		@Override
		public Iterator<String> iterator() {
			return this;
		}

	}
	
}
