import com.streamforge.buildlogic.lib
import com.streamforge.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("streamforge.android.library")
        pluginManager.apply("streamforge.android.compose")
        pluginManager.apply("streamforge.hilt")
        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", libs.lib("androidx-hilt-navigation-compose"))
            add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-navigation-compose"))
        }
    }
}

