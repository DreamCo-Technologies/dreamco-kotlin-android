plugins { kotlin("jvm") version "2.0.21" }
group = "com.dreamco"
version = "0.1.0"
repositories { mavenCentral() }
dependencies { testImplementation(kotlin("test-junit")) }
tasks.test { useJUnit() }
kotlin { jvmToolchain(17) }
