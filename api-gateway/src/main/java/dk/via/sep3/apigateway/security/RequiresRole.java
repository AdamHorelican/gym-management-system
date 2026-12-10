package dk.via.sep3.apigateway.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// only users with one of these roles may call the endpoint; checked by AuthInterceptor
// on a method it replaces the one on the class
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresRole {
  String[] value();
}
