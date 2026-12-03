# Java build and classpath

Run the Java commands from the repository root with JDK 25, Maven and the Weka 3.9.7 dependency configured. Run the build after setup and after Java source changes.

~~~bash
mvn -f weka_java/pom.xml package
~~~

Use `mvn -f weka_java/pom.xml clean package` after removing or moving a Java class to clear stale build files.

In PowerShell on Windows, set the classpath in the terminal where you run the Java commands.

~~~powershell
$CP = "weka_java/target/classes;weka_java/target/dependency/*"
~~~

In Git Bash on Windows, set the classpath in the terminal where you run the Java commands.

~~~bash
CP="weka_java/target/classes;weka_java/target/dependency/*"
~~~

On macOS and Linux, use a colon as the classpath separator.

~~~bash
CP="weka_java/target/classes:weka_java/target/dependency/*"
~~~

Return to the [workflow guides](../README.md) for each stage's inputs and commands.
