# Third-party notices

The [FinTrack MIT License](LICENSE) covers Aditya Kumar’s contributions. The following components retain their upstream copyrights and licenses.

## Files included in the source release

| Component | Distributed files | License and attribution |
| --- | --- | --- |
| Bootstrap 5.3.9 CSS | [Minified stylesheet](src/main/resources/static/vendor/bootstrap-5.3.9.min.css) | Copyright (c) 2011-2026 The Bootstrap Authors. The original banner and the full [Bootstrap MIT license](src/main/resources/static/vendor/BOOTSTRAP-LICENSE.txt) accompany the CSS. |
| Apache Maven Wrapper 3.3.4 | [Unix launcher](mvnw), [Windows launcher](mvnw.cmd) | The scripts carry Apache Software Foundation headers. The [Apache License 2.0](licenses/maven-wrapper/LICENSE) and [upstream NOTICE](licenses/maven-wrapper/NOTICE) include the applicable copyright and Gradle Wrapper attribution. |

The scripts were compared with the published only-script distribution, accounting for platform line endings. The bundled CSS matched the published 5.3.9 stylesheet byte for byte. [Maven Wrapper distribution](https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper-distribution/3.3.4/) · [Tagged Bootstrap release](https://github.com/twbs/bootstrap/releases/tag/v5.3.9)

## Dependencies resolved at build time

Maven downloads the libraries declared in the [project POM](pom.xml) and their transitive dependencies. Each library retains its own license. The source release excludes built JARs. A Spring Boot executable built locally embeds runtime libraries under `BOOT-INF/lib`, including their distributed license materials.

MySQL Connector/J 26.10.0 Community, present in the last verified build, includes its licensing manual as `LICENSE` inside the driver JAR. It specifies GPLv2 with additional permissions, including the Universal FOSS Exception v1.0. Distribution of an executable containing the driver is subject to those terms, including applicable source and notice obligations. [Oracle's Universal FOSS Exception](https://oss.oracle.com/licenses/universal-foss-exception/)
