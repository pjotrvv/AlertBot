#!/bin/sh
# Maven Wrapper - runs Maven via the embedded wrapper jar
exec java -Dmaven.multiModuleProjectDirectory="$(dirname "$0")" -classpath ".mvn/wrapper/maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain "$@"
