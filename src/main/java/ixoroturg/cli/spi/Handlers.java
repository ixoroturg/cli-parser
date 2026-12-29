package ixoroturg.cli.spi;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.*;
import java.net.InetSocketAddress;
import java.net.ProtocolFamily;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.SocketChannel;
import java.nio.channels.UnsupportedAddressTypeException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.*;

import ixoroturg.cli.spi.IParserProvider.Context;
import ixoroturg.cli.LimitException;
import ixoroturg.cli.NotAllowedException;
import ixoroturg.cli.ProcessException;
import ixoroturg.cli.ReflectionException;
import ixoroturg.cli.annotation.*;

public class Handlers {
	@FunctionalInterface 
	public interface Handler {
		public void handle(Context ctx, boolean writeToInstance) throws LimitException, ReflectionException, IOException, ProcessException, NotAllowedException;
		public default void handle(Context ctx) throws LimitException, ReflectionException, IOException, ProcessException, NotAllowedException{
			handle(ctx, true);
		}
		public default void handleObject(Context ctx) throws LimitException, ReflectionException, IOException, ProcessException, NotAllowedException{
			handle(ctx,false);
		}
	}
	static Map<Class<?>, Handler> map = new HashMap<>();

	private static int MIN = 0, MAX = 1;
	static long[] limits(AnnotatedElement elem){
		long max = Long.MAX_VALUE;
		long min = Long.MIN_VALUE;
		if(elem.isAnnotationPresent(Max.class)){
			max = elem.getAnnotation(Max.class).value();
		}
		if(elem.isAnnotationPresent(Min.class)){
			min = elem.getAnnotation(Min.class).value();
		}
		return new long[]{min,max};
	}

	static void checkLimits(double x, AnnotatedElement elem) throws LimitException{
		checkLimits((long)x, elem);
	}
	static void checkLimits(long x, AnnotatedElement elem) throws LimitException{
		long[] limits = limits(elem);
		if((limits[MIN] <= x) && (x <= limits[MAX])){
			throw new LimitException(x, limits[MIN], limits[MAX]);
		}
	}
	// static boolean checkLimits(double x, AnnotatedElement elem){
	// 	double max = Double.MAX_VALUE;
	// 	double min = Double.MIN_VALUE;
	// 	if(elem.isAnnotationPresent(Max.class)){
	// 		max = elem.getAnnotation(Max.class).value();
	// 	}
	// 	if(elem.isAnnotationPresent(Min.class)){
	// 		min = elem.getAnnotation(Min.class).value();
	// 	}
	// 	return (min <= x) && (x <= max);
	// }

	static <T> void checkAllowed(Context<T> ctx) throws NotAllowedException{
		if(ctx.allowed.get(ctx.elem) != null && ctx.allowed.get(ctx.elem).contains(ctx.arg)){
			throw new NotAllowedException(ctx.arg+" is not allowed\nAllowed: "+String.join(", ", ctx.allowed.get(ctx.elem).toArray(String[]::new)));
		}
	}
	static {
		// System.out.println("Заполнение мапы");
		
		Handler collectionHandler = (ctx, write) -> {
			try {
				AnnotatedElement elem = ctx.elem;
				// Object obj = null;
				Class<?> coll = null;
				Class<?> type = null;
				if(elem instanceof Field f){
					coll = f.getType();
					type = (Class<?>)((ParameterizedType) f.getGenericType()).getActualTypeArguments()[0];
				} else if(elem instanceof Method m){
					Parameter[] pars = m.getParameters();
					Parameter par = pars[0];
					coll = par.getType();
					type = (Class<?>)((ParameterizedType) par.getParameterizedType()).getActualTypeArguments()[0];
				}
				Method of = coll.getDeclaredMethod("of", Object[].class);
				String[] args = ctx.split();
				Object[] objs = new Object[args.length];

				Handler handler = Handlers.map.get(type);
				for(int i = 0; i < objs.length; i++){
					ctx.arg = args[i];
					handler.handleObject(ctx);
					objs[i] = ctx.parsedObject;
				}
				Object result = of.invoke(null, objs);
				if(write){
					if(elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				} else {
					ctx.parsedObject = result;
				}
			} catch (IllegalArgumentException | IllegalAccessException | NoSuchMethodException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		};

		Handler arrayHandler = (ctx, write) -> {
			try{
				AnnotatedElement elem = ctx.elem;
				Class<?> type = null;
				if(elem instanceof Field f){
					type = f.getType().getComponentType();
				} else if(elem instanceof Method m) {
					Parameter par = m.getParameters()[0];
					type = par.getType();
				}
				String[] args = ctx.split();
				Object[] objs = new Object[args.length];
				Handler handler = Handlers.map.get(type);
				for(int i = 0; i < objs.length; i++){
					ctx.arg = args[i];
					handler.handleObject(ctx);
					objs[i] = ctx.parsedObject;
				}
				if(write){
					if(elem instanceof Field f){
						f.set(ctx.instance, objs);
					} else if(elem instanceof Method m) {
						m.invoke(ctx.instance, objs);
					}
				} else {
					ctx.parsedObject = objs;
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		};
		
		map.put(Set.class, collectionHandler);
		map.put(List.class, collectionHandler);

		map.put(byte[].class, (ctx, write) -> {
			try{
				arrayHandler.handleObject(ctx);
				Object[] res = (Object[]) ctx.parsedObject;
				byte[] result = new byte[res.length];
				for(int i = 0; i < res.length; i++){
					result[i] = (byte)res[i];
				}
				if(write){
					if(ctx.elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(ctx.elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		});
		map.put(short[].class, (ctx, write) -> {
			try{
				arrayHandler.handleObject(ctx);
				Object[] res = (Object[]) ctx.parsedObject;
				short[] result = new short[res.length];
				for(int i = 0; i < res.length; i++){
					result[i] = (short)res[i];
				}
				if(write){
					if(ctx.elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(ctx.elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		});
		map.put(int[].class, (ctx, write) -> {
			try{
				arrayHandler.handleObject(ctx);
				Object[] res = (Object[]) ctx.parsedObject;
				int[] result = new int[res.length];
				for(int i = 0; i < res.length; i++){
					result[i] = (int)res[i];
				}
				if(write){
					if(ctx.elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(ctx.elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		});
		map.put(long[].class, (ctx, write) -> {
			try{
				arrayHandler.handleObject(ctx);
				Object[] res = (Object[]) ctx.parsedObject;
				long[] result = new long[res.length];
				for(int i = 0; i < res.length; i++){
					result[i] = (long)res[i];
				}
				if(write){
					if(ctx.elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(ctx.elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		});
		map.put(float[].class, (ctx, write) -> {
			try{
				arrayHandler.handleObject(ctx);
				Object[] res = (Object[]) ctx.parsedObject;
				float[] result = new float[res.length];
				for(int i = 0; i < res.length; i++){
					result[i] = (float)res[i];
				}
				if(write){
					if(ctx.elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(ctx.elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		});
		map.put(double[].class, (ctx, write) -> {
			try{
				arrayHandler.handleObject(ctx);
				Object[] res = (Object[]) ctx.parsedObject;
				double[] result = new double[res.length];
				for(int i = 0; i < res.length; i++){
					result[i] = (double)res[i];
				}
				if(write){
					if(ctx.elem instanceof Field f){
						f.set(ctx.instance, result);
					} else if(ctx.elem instanceof Method m){
						m.invoke(ctx.instance, result);
					}
				}
			} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException | ArrayIndexOutOfBoundsException e) {
				throw new ReflectionException(e);
			}
		});

		map.put(String[].class, arrayHandler);
		map.put(File[].class, arrayHandler);
		map.put(Path[].class, arrayHandler);
		map.put(Socket[].class, arrayHandler);
		map.put(SocketChannel[].class, arrayHandler);
		map.put(Instant[].class, arrayHandler);
		map.put(Date[].class, arrayHandler);
		map.put(LocalDateTime[].class, arrayHandler);
		map.put(ZonedDateTime[].class, arrayHandler);
		map.put(Calendar[].class, arrayHandler);
			
		map.put(byte.class, (ctx, write)->{
				try {
					String arg = ctx.arg;
					byte b = Byte.parseByte(arg);
					checkLimits(b, ctx.elem);
					// if(!checkLimits(b, ctx.elem)){
					// 	throw new LimitException(b, limits(ctx.elem));
					// }
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.setByte(ctx.instance, b);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, b);
						}
					} else {
						ctx.parsedObject = (Byte)b;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(short.class, (ctx, write)->{
				try {
					String arg = ctx.arg;
					short s = Short.parseShort(arg);
					checkLimits(s, ctx.elem);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.setShort(ctx.instance, s);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, s);
						}
					} else {
						ctx.parsedObject = (Short)s;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(int.class, (ctx, write)->{
				try {
					String arg = ctx.arg;
					int i = Integer.parseInt(arg);
					checkLimits(i, ctx.elem);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
									f.setInt(ctx.instance, i);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, i);
						}
					} else {
						ctx.parsedObject = (Integer)i;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(long.class, (ctx, write)->{
				try {
					String arg = ctx.arg;
					long l = Long.parseLong(arg);
					checkLimits(l, ctx.elem);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.setLong(ctx.instance, l);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, l);
						}
					} else {
						ctx.parsedObject = (Long)l;
					}
					
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(float.class, (ctx, write)->{
				try {
					String arg = ctx.arg;
					float f = Float.parseFloat(arg);
					checkLimits(f, ctx.elem);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field field){
									field.setFloat(ctx.instance, f);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, f);
						}
					} else {
						ctx.parsedObject = (Float)f;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(double.class, (ctx, write)->{
				try {
					String arg = ctx.arg;
					double d = Double.parseDouble(arg);
					checkLimits(d, ctx.elem);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
									f.setDouble(ctx.instance, d);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, d);
						}
					} else {
						ctx.parsedObject = (Double)d;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(boolean.class, (ctx, write)->{
				try {
					boolean result = true;
					if(ctx.elem.isAnnotationPresent(Reverse.class)){
						result = !result;
					}
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.setBoolean(ctx.instance, result);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, result);
						}
					} else {
						ctx.parsedObject = (Boolean)result;
					}
					// ctx.pointer--;
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(String.class, (ctx, write)->{
				try {
					checkAllowed(ctx);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, ctx.arg);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, ctx.arg);
						}
					} else {
						ctx.parsedObject = ctx.arg;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(File.class, (ctx, write)->{
				try {
					File file = new File(ctx.arg);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, file);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, file);
						}
					} else {
						ctx.parsedObject = file;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(Path.class, (ctx, write)->{
				try {
					Path path = Path.of(ctx.arg);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, path);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, path);
						}
					} else {
						ctx.parsedObject = path;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(Instant.class, (ctx, write)->{
				try {
					Instant time = Instant.parse(ctx.arg);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, time);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, time);
						}
					} else {
						ctx.parsedObject = time;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(Date.class, (ctx, write)->{
				try {
					Instant time = Instant.parse(ctx.arg);
					Date date = Date.from(time);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, date);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, date);
						}
					} else {
						ctx.parsedObject = date;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(ZonedDateTime.class, (ctx, write)->{
				try {
					ZonedDateTime date = ZonedDateTime.parse(ctx.arg);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, date);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, date);
						}
					} else {
						ctx.parsedObject = date;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(LocalDateTime.class, (ctx, write)->{
				try {
					LocalDateTime date = LocalDateTime.parse(ctx.arg);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, date);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, date);
						}
					} else {
						ctx.parsedObject = date;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(Calendar.class, (ctx, write)->{
				try {
					Instant time = Instant.parse(ctx.arg);
					Date date = Date.from(time);
					Calendar cal = Calendar.getInstance();
					cal.setTime(date);
					if(write){
						AnnotatedElement elem = ctx.elem;
						if(elem instanceof Field f){
							f.set(ctx.instance, cal);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, cal);
						}
					} else {
						ctx.parsedObject = cal;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		map.put(Socket.class, (ctx, write)->{
				try {
					String host = "localhost";
					int port = 80;
					AnnotatedElement elem = ctx.elem;
					if(elem.isAnnotationPresent(SocketAddress.class)){
						SocketAddress sock = elem.getAnnotation(SocketAddress.class);
						if(sock.hostname() != null){
							host = sock.hostname();
						}
						if(sock.port() != -1){
							port = sock.port();
						}
					}
					String addr = ctx.arg;
					int index = addr.indexOf(":");
					// try{
						if(index != -1){
							String[] sp = addr.split(":");
							host = sp[0];
							port = Integer.parseInt(sp[1]);
						} else {
							index = addr.indexOf(".");
							if(index == -1){
								port = Integer.parseInt(addr);
							} else {
								host = addr;
							}
						}
					Socket socket = null;
					socket = new Socket(host, port);
					if(write){
						if(elem instanceof Field f){
							f.set(ctx.instance, socket);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, socket);
						}
					} else {
						ctx.parsedObject = socket;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				}
			});
		// map.put(ServerSocket.class, (ctx, write)->{
		// 		try {
		// 			String host = "localhost";
		// 			int port = 80;
		// 			AnnotatedElement elem = ctx.elem;
		// 			if(elem.isAnnotationPresent(SocketAddress.class)){
		// 				SocketAddress sock = elem.getAnnotation(SocketAddress.class);
		// 				if(sock.hostname() != null){
		// 					host = sock.hostname();
		// 				}
		// 				if(sock.port() != -1){
		// 					port = sock.port();
		// 				}
		// 			}
		// 			String addr = ctx.arg;
		// 			int index = addr.indexOf(":");
		// 			// try{
		// 				if(index != -1){
		// 					String[] sp = addr.split(":");
		// 					host = sp[0];
		// 					port = Integer.parseInt(sp[1]);
		// 				} else {
		// 					index = addr.indexOf(".");
		// 					if(index == -1){
		// 						port = Integer.parseInt(addr);
		// 					} else {
		// 						host = addr;
		// 					}
		// 				}
		// 			ServerSocket socket = null;
		// 			// new ServerSocket(port, 10, bindAddr)
		// 			// socket = new ServerSocket(port);
		// 			if(write){
		// 				if(elem instanceof Field f){
		// 					f.set(ctx.instance, socket);
		// 				} else if (elem instanceof Method m){
		// 					m.invoke(ctx.instance, socket);
		// 				}
		// 			} else {
		// 				ctx.parsedObject = socket;
		// 			}
		// 		} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
		// 			throw new ReflectionException(e);
		// 		}
		// 	});
		map.put(SocketChannel.class, (ctx, write)->{
				try {
					String host = "localhost";
					int port = 80;
					String unix = null;
					AnnotatedElement elem = ctx.elem;
					if(elem.isAnnotationPresent(SocketAddress.class)){
						SocketAddress sock = elem.getAnnotation(SocketAddress.class);
						if(sock.hostname() != null){
							host = sock.hostname();
						}
						if(sock.port() != -1){
							port = sock.port();
						}
						if(sock.unix() != null){
							unix = sock.unix();
						}
					}
					String addr = ctx.arg;
					SocketChannel channel = null;
					int index = addr.indexOf(":");
					try{
						if(index != -1){
							String[] sp = addr.split(":");
							host = sp[0];
							port = Integer.parseInt(sp[1]);
						} else {
							index = addr.indexOf(".");
							if(index == -1){
								port = Integer.parseInt(addr);
							} else {
								host = addr;
							}
						}
						channel = SocketChannel.open(StandardProtocolFamily.INET);
						channel.bind(new InetSocketAddress(host, port));
					}catch(NumberFormatException e){
						
					}catch(UnsupportedAddressTypeException e){
						channel = SocketChannel.open(StandardProtocolFamily.INET6);
						try{
							channel.bind(new InetSocketAddress(host, port));
						}catch(UnsupportedAddressTypeException e2){
							channel = SocketChannel.open(StandardProtocolFamily.UNIX);
							channel.bind(UnixDomainSocketAddress.of(addr));
						}
					}
					if(write){
						if(elem instanceof Field f){
							f.set(ctx.instance, channel);
						} else if (elem instanceof Method m){
							m.invoke(ctx.instance, channel);
						}
					} else {
						ctx.parsedObject = channel;
					}
				} catch (IllegalArgumentException | IllegalAccessException | InvocationTargetException e) {
					throw new ReflectionException(e);
				} catch(IOException e){
					// На всякий случай отдельный выброс IOException
					throw e;
				}
				catch(Exception e){
					throw new ProcessException(e);
				}
			});
	}
}
