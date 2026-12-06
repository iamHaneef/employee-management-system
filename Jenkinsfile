// Pipeline: GitHub -> Maven -> unit tests -> JAR -> image -> local registry -> run from registry.
// Needs on the Jenkins machine: Git, JDK 17+, Maven, Docker Desktop (running), curl.
// Needs a Jenkins credential with ID 'ems-db-credentials' (Username with password).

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

        triggers {
        pollSCM('H/2 * * * *')
    }

    environment {
        IMAGE_NAME       = 'employee-management-system'
        CONTAINER_ENGINE = 'podman'
        // Our local registry uses plain HTTP. Podman needs this flag; for Docker set it to ''.
        TLS_OPTION       = '--tls-verify=false'
        REGISTRY_HOST    = 'localhost:5000'
        REGISTRY_IMAGE   = "${REGISTRY_HOST}/${IMAGE_NAME}"
    }

    stages {
        stage('Checkout') {
            steps {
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
                script {
                    runCmd("${CONTAINER_ENGINE} build -t ${IMAGE_NAME}:${BUILD_NUMBER} -t ${IMAGE_NAME}:latest .")
                }
            }
        }

        stage('Start Local Registry') {
            steps {
                // Starts the registry if it exists, otherwise creates it (port 5000 on this PC).
                script {
                    runCmd("${CONTAINER_ENGINE} start ems-registry || ${CONTAINER_ENGINE} run -d -p 5000:5000 -v ems-registry-data:/var/lib/registry --restart unless-stopped --name ems-registry docker.io/library/registry:2")
                }
            }
        }

        stage('Tag and Push to Registry') {
            steps {
                script {
                    runCmd("${CONTAINER_ENGINE} tag ${IMAGE_NAME}:${BUILD_NUMBER} ${REGISTRY_IMAGE}:${BUILD_NUMBER}")
                    runCmd("${CONTAINER_ENGINE} tag ${IMAGE_NAME}:${BUILD_NUMBER} ${REGISTRY_IMAGE}:latest")
                    runCmd("${CONTAINER_ENGINE} push ${TLS_OPTION} ${REGISTRY_IMAGE}:${BUILD_NUMBER}")
                    runCmd("${CONTAINER_ENGINE} push ${TLS_OPTION} ${REGISTRY_IMAGE}:latest")
                }
            }
        }

        stage('Show Image and Registry Content') {
            steps {
                script {
                    echo "Image created: ${IMAGE_NAME}:${BUILD_NUMBER}"
                    echo "Image stored in registry as: ${REGISTRY_IMAGE}:${BUILD_NUMBER}"
                    runCmd("${CONTAINER_ENGINE} images ${IMAGE_NAME}")
                    runCmd("${CONTAINER_ENGINE} images ${REGISTRY_IMAGE}")
                    runCmd("curl -s http://${REGISTRY_HOST}/v2/_catalog")
                    runCmd("curl -s http://${REGISTRY_HOST}/v2/${IMAGE_NAME}/tags/list")
                }
            }
        }

        stage('Run Container From Registry') {
            environment {
                // The container reaches PostgreSQL on this PC through host.docker.internal.
                // The container reaches PostgreSQL on this PC through host.containers.internal.
                DB_URL = 'jdbc:postgresql://host.containers.internal:5432/employee_management_db'
            }
            steps {
                script {
                    // Remove the local registry-named tags so the next command truly pulls from the registry.
                    runCmd("${CONTAINER_ENGINE} rmi ${REGISTRY_IMAGE}:${BUILD_NUMBER} ${REGISTRY_IMAGE}:latest")
                    runCmd("${CONTAINER_ENGINE} pull ${TLS_OPTION} ${REGISTRY_IMAGE}:${BUILD_NUMBER}")

                    withCredentials([usernamePassword(
                            credentialsId: 'ems-db-credentials',
                            usernameVariable: 'DB_USER',
                            passwordVariable: 'DB_PASSWORD')]) {
                        // Menu choices fed to the console app: 2 = View All Employees, 6 = Exit.
                        // "-e NAME" without a value passes the variable from the environment.
                        if (isUnix()) {
                            sh "printf '2\\n6\\n' | ${CONTAINER_ENGINE} run --rm -i -e DB_URL -e DB_USER -e DB_PASSWORD ${REGISTRY_IMAGE}:${BUILD_NUMBER}"
                        } else {
                            bat "(echo 2& echo 6)| ${CONTAINER_ENGINE} run --rm -i -e DB_URL -e DB_USER -e DB_PASSWORD ${REGISTRY_IMAGE}:${BUILD_NUMBER}"
                        }
                    }
                }
            }
        }
    }

    post {
        success {
            echo "Build ${BUILD_NUMBER} succeeded. Image: ${REGISTRY_IMAGE}:${BUILD_NUMBER}"
        }
        failure {
            echo "Build ${BUILD_NUMBER} FAILED. Open the red stage and read its console output."
        }
    }
}