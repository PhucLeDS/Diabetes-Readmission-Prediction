# Environment setup

Set up the Python and Java environments from the repository root. Python 3.13 has been tested. You may use an existing Python installation and an existing JDK and Maven installation.

## Python environment

Create and activate a virtual environment, then install the project dependencies. On Windows PowerShell:

~~~powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m pip check
~~~

On macOS or Linux, activate the environment with `source .venv/bin/activate`. Activate it again in each new terminal.

Register the project notebook kernel with an inline plotting backend:

~~~bash
python -m ipykernel install --sys-prefix --name readmission --display-name "Readmission" --env MPLBACKEND module://matplotlib_inline.backend_inline
~~~

Select **Readmission** when running notebooks. If the environment is recreated, register the kernel again.

## Java environment

The project requires JDK 25, Maven and Weka 3.9.7. Set `JAVA_HOME` to your JDK and make sure `java -version` and `mvn -version` use that JDK. The project checks the JDK major version, so a particular vendor or JDK patch version is not required.

Download the platform-independent `weka-3-9-7.zip` from the [Weka download page](https://waikato.github.io/weka-wiki/downloading_weka/) or the [Weka 3.9.7 archive](https://sourceforge.net/projects/weka/files/weka-3-9/3.9.7/). Extract it and locate `weka.jar`. Its SHA-256 must be `e60ffffbebbb49d1805a2b77075c869706802af93b8e876a8e0ac9a435698cc3`, as required by the Java runtime check.

On Windows PowerShell, set the path and check the checksum:

~~~powershell
$WekaJar = 'C:\path\to\weka-3-9-7\weka.jar'
Get-FileHash -LiteralPath $WekaJar -Algorithm SHA256
~~~

On macOS or Linux, set `WekaJar` to the JAR path and use `shasum -a 256 "$WekaJar"` to check it. After verifying the checksum, register the JAR in the local Maven repository:

~~~bash
mvn org.apache.maven.plugins:maven-install-plugin:3.1.4:install-file "-Dfile=$WekaJar" "-DgroupId=local.weka" "-DartifactId=weka" "-Dversion=3.9.7" "-Dpackaging=jar" "-DgeneratePom=true"
~~~

The command works in PowerShell and in shells that use `$WekaJar`. Each person registers the JAR on their own machine. The [Java guide](java/README.md) explains the build and classpath.

## Continue

Follow the [workflow guides](README.md) for source data, stage order and commands. Dependency ranges allow compatible releases. The verified baseline used Python 3.13.5 and the lower-bound library versions in `requirements.txt`; other combinations should be checked against the published results. Runtime versions and figure bytes can differ across environments.
