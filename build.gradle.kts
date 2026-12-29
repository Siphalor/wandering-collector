import de.siphalor.jcyo.gradle.JcyoTask

plugins {
	java
	`maven-publish`
	alias(mcLibs.plugins.smcmtk)
	alias(mcLibs.plugins.fabric.loom)
	alias(libs.plugins.jcyo)
	alias(libs.plugins.licenser)
	alias(libs.plugins.modPublisher)
}

val minecraftVersion = mcLibs.versions.minecraft.get()
val artifactId = "wandering-collectot-mc$minecraftVersion"
val publicationArtifactId = artifactId
group = property("maven.group") as String
val shortVersion = property("version") as String
version = "$shortVersion+mc$minecraftVersion"

base {
	archivesName.set(artifactId)
}

license {
	rule(file("LICENSE_HEADER"))
	include("**/*.java")
}

repositories {
	maven {
		name = "Siphalor"
		url = uri("https://maven.siphalor.de/")
		mavenContent {
			includeGroupAndSubgroups("de.siphalor")
		}
	}
	maven {
		name = "TerraformersMC"
		url = uri("https://maven.terraformersmc.com/releases")
	}
	maven {
		name = "Nucleoid"
		url = uri("https://maven.nucleoid.xyz")
		mavenContent {
			includeGroupAndSubgroups("eu.pb4")
		}
	}
	maven {
		name = "Jitpack"
		url = uri("https://jitpack.io")
		mavenContent {
			includeGroupAndSubgroups("com.github")
		}
	}
	mavenLocal()
}

smcmtk {
	useMojangMappings()
	createModConfigurations(listOf(sourceSets.main.get()))
}

dependencies {
	minecraft(mcLibs.minecraft)
	"modImplementation"(libs.fabric.loader)

	for (module in listOf("fabric-api-base", "fabric-networking-api-v1", "fabric-registry-sync-v0")) {
		val dependency = requireNotNull(fabricApi.module(module, mcLibs.versions.fabric.api.get()))
		"modImplementation"(dependency)
		include(dependency)
	}

	"modCompileOnly"(mcLibs.modmenu) {
		exclude(group = "net.fabricmc.fabric-api")
	}
	"modLocalRuntime"(mcLibs.modmenu) {
		exclude(group = "net.fabricmc.fabric-api")
	}
	"modLocalRuntime"("net.fabricmc.fabric-api:fabric-api:${mcLibs.versions.fabric.api.get()}")

	include(mcLibs.bundles.config)
	"modApi"(mcLibs.bundles.config) {
		exclude(group = "net.fabricmc.fabric-api")
	}

	testImplementation(libs.junit)
	testImplementation(libs.assertj)
	testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.processResources {
	inputs.property("version", project.version)

	filesMatching("fabric.mod.json") {
		expand("version" to project.version)
	}
}

java {
	sourceCompatibility = JavaVersion.toVersion(mcLibs.versions.java.get())
	targetCompatibility = JavaVersion.toVersion(mcLibs.versions.java.get())
	withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release.set(mcLibs.versions.java.get().toInt())
}

tasks.test {
	useJUnitPlatform()
}

val jcyo = tasks.register("jcyo") {
	description = "Run all JCYO tasks"
	dependsOn(tasks.withType<JcyoTask>())
}

fun registerJcyoTask(dir: String): TaskProvider<JcyoTask> {
	return tasks.register<JcyoTask>("${dir}Jcyo") {
		description = "Run JCYO preprocessor for $dir"

		inputDirectory = file("src/$dir/java")
		variables = smcmtk.mcProps.map { properties ->
			properties.filterKeys { it.startsWith("preprocessor.") }
				.mapKeys { (key, _) -> key.substring("preprocessor.".length) }
		}
		importOrder = listOf("", "net.minecraft", "\\#")
	}
}
val mainJcyo = registerJcyoTask("main")
val testJcyo = registerJcyoTask("test")

tasks.compileJava {
	dependsOn(mainJcyo)
}

tasks.compileTestJava {
	dependsOn(testJcyo)
}

tasks.jar {
	from(file("LICENSE"))
}

publishing {
	publications {
		create<MavenPublication>("mod") {
			this.artifactId = publicationArtifactId
			version = shortVersion
			from(components["java"])
		}
		create<MavenPublication>("legacyRelocation") {
			groupId = "de.siphalor"
			this.artifactId = "wanderingcollector-${minecraftVersion.split(".").take(2).joinToString(".")}"
			version = project.version.toString()
			pom {
				withXml {
					val relocation = asNode()
						.appendNode("distributionManagement")
						.appendNode("relocation")
					relocation.appendNode("groupId", project.group.toString())
					relocation.appendNode("artifactId", publicationArtifactId)
					relocation.appendNode("version", shortVersion)
				}
			}
		}
	}

	repositories {
		if (project.hasProperty("siphalor.maven.user")) {
			maven {
				name = "Siphalor"
				url = uri("https://maven.siphalor.de/upload.php")
				credentials {
					username = project.property("siphalor.maven.user") as String
					password = project.property("siphalor.maven.password") as String
				}
			}
		}
	}
}

publisher {
	apiKeys {
		project.findProperty("modrinth.token")?.let { modrinth(it as String) }
		project.findProperty("curseforge.token")?.let { curseforge(it as String) }
		project.findProperty("github.token")?.let { github(it as String) }
	}

	curseID = "443476"
	modrinthID = "enYiOcBu"
	artifact.set(tasks.findByName("remapJar") ?: tasks.jar)
	projectVersion = project.version as String
	versionType = property("version.type") as String
	loaders = listOf("fabric")
	curseEnvironment = "both"
	gameVersions = smcmtk.mcProps.getting("mc.version.supported").map { it.split(", ") }
	displayName = "[${smcmtk.mcProps.getting("mc.version.title").get()}] $shortVersion"
	changelog.set(providers.exec {
		commandLine("git", "log", "-1", "--format=format:## %s%n%n%b%nRelease by %an", "--grep", "Version")
	}.standardOutput.asText.map { it.trim() })

	curseDepends {
		embedded("fabric-api")
		optional("modmenu")
	}
	modrinthDepends {
		optional("modmenu")
	}

	github {
		repo("Siphalor/wandering-collector")
		tag(shortVersion)
		displayName(shortVersion)
		createTag(true)
		createRelease(true)
	}
}
