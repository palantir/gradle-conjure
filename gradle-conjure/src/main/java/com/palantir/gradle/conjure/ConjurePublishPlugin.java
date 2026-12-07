/*
 * (c) Copyright 2018 Palantir Technologies Inc. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.palantir.gradle.conjure;

import com.palantir.gradle.conjure.api.ConjurePublishExtension;
import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.UnknownDomainObjectException;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.api.publish.maven.plugins.MavenPublishPlugin;
import org.gradle.api.tasks.TaskProvider;

public final class ConjurePublishPlugin implements Plugin<Project> {

    @SuppressWarnings("for-rollout:ConfigurationAvoidanceRegistration")
    @Override
    public void apply(Project project) {
        // Ensure publishing exists before configuring IR publishing
        project.getPluginManager().apply(MavenPublishPlugin.class);
        project.getPluginManager().apply(ConjurePlugin.class);

        TaskProvider<CompileIrTask> compileIr = getCompileIrTask(project);

        ConjurePublishExtension extension =
                project.getExtensions().create(ConjurePublishExtension.EXTENSION_NAME, ConjurePublishExtension.class);
        extension.getIrFile().convention(compileIr.flatMap(CompileIrTask::getOutputIrFile));

        // Configure publishing
        project.getExtensions().configure(PublishingExtension.class, publishing -> {
            publishing.publications(publications -> {
                publications.create(
                        "conjure",
                        MavenPublication.class,
                        mavenPublication -> mavenPublication.artifact(
                                extension.getIrFile(), mavenArtifact -> mavenArtifact.setExtension("conjure.json")));
            });
        });
    }

    private TaskProvider<CompileIrTask> getCompileIrTask(Project project) {
        TaskProvider<CompileIrTask> compileIr = null;
        try {
            compileIr = project.getTasks().named(ConjurePlugin.CONJURE_IR, CompileIrTask.class);
        } catch (UnknownDomainObjectException e) {
            throw new GradleException("Unable to find compileIr task", e);
        }
        return compileIr;
    }
}
