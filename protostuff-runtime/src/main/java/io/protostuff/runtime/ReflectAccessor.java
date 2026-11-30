//========================================================================
//Copyright 2016 David Yu
//------------------------------------------------------------------------
//Licensed under the Apache License, Version 2.0 (the "License");
//you may not use this file except in compliance with the License.
//You may obtain a copy of the License at 
//http://www.apache.org/licenses/LICENSE-2.0
//Unless required by applicable law or agreed to in writing, software
//distributed under the License is distributed on an "AS IS" BASIS,
//WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
//See the License for the specific language governing permissions and
//limitations under the License.
//========================================================================

package io.protostuff.runtime;


/**
 * Read/write from/to fields using reflection.
 * 
 * @author David Yu
 * @created Oct 11, 2016
 */
public final class ReflectAccessor extends Accessor
{
    static final Accessor.Factory FACTORY = new Factory()
    {
        public Accessor create(java.lang.reflect.Field f)
        {
            return new ReflectAccessor(f);
        }
    };
    
    
    public ReflectAccessor(java.lang.reflect.Field f)
    {
        super(f);
        setAccessible(f);
    }

    /**
     * Makes {@code member} accessible. When {@code setAccessible} fails, as on
     * Java 16 or later for members of JDK classes whose packages are not
     * opened, this tries Burningwave Reflection ({@code org.burningwave:reflection})
     * if it is in the class path together with ToolFactory JVM Driver
     * ({@code io.github.toolfactory:jvm-driver}). Both are accessed through
     * reflection, so protostuff does not depend on them.
     */
    static void setAccessible(java.lang.reflect.AccessibleObject member)
    {
        try
        {
            member.setAccessible(true);
        }
        catch (RuntimeException e)
        {
            if (!BurningwaveReflection.setAccessible(member))
                throw e;
        }
    }

    /**
     * Sets the value of {@code field} in {@code target}. When {@code Field.set}
     * is denied, as on Java 26 or later for the final fields of JDK classes
     * whose packages are not opened, this tries Burningwave Reflection as
     * {@link #setAccessible(java.lang.reflect.AccessibleObject)} does.
     */
    static void set(java.lang.reflect.Field field, Object target, Object value)
            throws IllegalAccessException
    {
        try
        {
            field.set(target, value);
        }
        catch (IllegalAccessException e)
        {
            if (!BurningwaveReflection.setFieldValue(target, field, value))
                throw e;
        }
    }

    private static final class BurningwaveReflection
    {
        private static final Object FACADE;
        private static final java.lang.reflect.Method SET_ACCESSIBLE;
        private static final java.lang.reflect.Method SET_FIELD_VALUE;

        static
        {
            Object facade = null;
            java.lang.reflect.Method setAccessible = null;
            java.lang.reflect.Method setFieldValue = null;
            try
            {
                Class<?> facadeClass = Class.forName(
                        "org.burningwave.reflection.Facade", true,
                        ReflectAccessor.class.getClassLoader());
                Object instance = facadeClass.getField("INSTANCE").get(null);
                // the driver is null when ToolFactory JVM Driver is not available
                if (facadeClass.getMethod("getDriver").invoke(instance) != null)
                {
                    setAccessible = facadeClass.getMethod("setAccessible",
                            java.lang.reflect.AccessibleObject.class, boolean.class);
                    setFieldValue = facadeClass.getMethod("setFieldValue",
                            Object.class, java.lang.reflect.Field.class, Object.class);
                    facade = instance;
                }
            }
            catch (Throwable t)
            {
                // Burningwave Reflection is not available
            }
            FACADE = facade;
            SET_ACCESSIBLE = setAccessible;
            SET_FIELD_VALUE = setFieldValue;
        }

        static boolean setFieldValue(Object target, java.lang.reflect.Field field,
                Object value)
        {
            if (FACADE == null)
                return false;

            try
            {
                SET_FIELD_VALUE.invoke(FACADE, target, field, value);
                return true;
            }
            catch (Throwable t)
            {
                return false;
            }
        }

        private BurningwaveReflection()
        {
        }

        static boolean setAccessible(java.lang.reflect.AccessibleObject member)
        {
            if (FACADE == null)
                return false;

            try
            {
                SET_ACCESSIBLE.invoke(FACADE, member, Boolean.TRUE);
                return true;
            }
            catch (Throwable t)
            {
                return false;
            }
        }
    }
    
    @Override
    public void set(Object owner, Object value)
    {
        try
        {
            set(f, owner, value);
        }
        catch (IllegalArgumentException e)
        {
            throw new RuntimeException(e);
        }
        catch (IllegalAccessException e)
        {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T get(Object owner)
    {
        try
        {
            return (T)f.get(owner);
        }
        catch (IllegalArgumentException e)
        {
            throw new RuntimeException(e);
        }
        catch (IllegalAccessException e)
        {
            throw new RuntimeException(e);
        }
    }
}