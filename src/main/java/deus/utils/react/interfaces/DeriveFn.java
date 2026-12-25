package deus.utils.react.interfaces;


@FunctionalInterface
public interface DeriveFn<T> {
	T run(T arg);
}
