// Declarative pipeline: GitHub -> Maven -> unit tests -> JAR -> container image.
// Needs on the Jenkins agent: Git, JDK 17+, Maven and Docker (or Podman) on the PATH.
// Plugins used: Git (for "checkout scm") and JUnit (for the test report).

// Runs a command with "sh" on Linux/macOS agents and "bat" on Windows agents.
// In a declarative pipeline it must be called inside a script { } block.
def runCmd(String command) {
    if (isUnix()) {
        sh command
    } else {
        bat command
    }
}

pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        IMAGE_NAME       = 'employee-management-system'
        // 'docker' or 'podman'
        CONTAINER_ENGINE = 'docker'
    }

    stages {
        stage('Checkout') {
            steps {
                // Uses the repository configured in the job ("Pipeline script from SCM").
                checkout scm
            }
        }

        stage('Maven Clean') {
            steps {
                script { runCmd('mvn -B clean') }
            }
        }

        stage('Compile') {
            steps {
                script { runCmd('mvn -B compile') }
            }
        }

        stage('Unit Tests') {
            steps {
                // A failing test makes this command (and the pipeline) fail.
                script { runCmd('mvn -B test') }
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                    archiveArtifacts artifacts: 'target/surefire-reports/**', allowEmptyArchive: true
                }
            }
        }

        stage('Package') {
            steps {
                // Tests already ran in the previous stage.
                script { runCmd('mvn -B package -DskipTests') }
            }
            post {
                success {
                    archiveArtifacts artifacts: 'target/ems.jar', fingerprint: true
                }
            }
        }

        stage('Build Container Image') {
            steps {
                // Built locally only. Nothing is pushed to any registry.
                script {
                    runCmd("${CONTAINER_ENGINE} build -t ${IMAGE_NAME}:${BUILD_NUMBER} -t ${IMAGE_NAME}:latest .")
                }
            }
        }
    }

    post {
        success {
            echo "Build ${BUILD_NUMBER} succeeded. Local image: ${IMAGE_NAME}:${BUILD_NUMBER}"
        }
        failure {
            echo "Build ${BUILD_NUMBER} FAILED. Open the stage that is red and read its console output."
        }
    }
}