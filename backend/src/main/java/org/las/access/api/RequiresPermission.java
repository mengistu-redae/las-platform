package org.las.access.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Protects a method with a permission check (business object × action), never a role name (Section
 * 8.1 of docs/system-design.md: "Endpoints check permissions ... never role names").
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RequiresPermission {
  String object();

  String action();
}
