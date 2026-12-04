// Un solo Jenkinsfile para los 2 pipelines. Cada job de Jenkins esta amarrado a su rama:
//   ruta-viva-test -> */test     ruta-viva-prod -> */prod
// La rama decide el ambiente y con eso el .env (credencial de Jenkins) que se usa.
pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
    }

    stages {
        stage('Definir ambiente') {
            steps {
                script {
                    def rama = env.GIT_BRANCH.replaceFirst('origin/', '')
                    if (!(rama in ['test', 'prod'])) {
                        error "La rama '${rama}' no se despliega: solo test y prod"
                    }
                    env.AMBIENTE = rama
                    env.COMPOSE_PROJECT_NAME = "ruta-${rama}"
                    currentBuild.description = "Despliegue a ${rama}"
                }
            }
        }
        stage('Preparar .env') {
            steps {
                withCredentials([file(credentialsId: "ruta-env-${env.AMBIENTE}", variable: 'ENV_FILE')]) {
                    sh '''
                        rm -f .env
                        cp "$ENV_FILE" .env
                        chmod 600 .env
                        # Evita desplegar prod con el .env de test o al reves
                        grep -Eq "^ENV_AMBIENTE=$AMBIENTE([[:space:]]|$)" .env
                    '''
                }
            }
        }
        stage('Construir imágenes') {
            steps {
                sh 'docker compose build'
            }
        }
        stage('Levantar servicios') {
            steps {
                sh 'docker compose up -d --force-recreate --remove-orphans'
            }
        }
        stage('Verificar') {
            steps {
                // Spring tarda en arrancar: esperamos hasta 4 min
                sh '''
                    PUERTO=$(docker compose port api 8080 | head -1 | sed 's/.*://')
                    for i in $(seq 1 48); do
                        if curl -fs "http://localhost:$PUERTO/health"; then
                            echo ""
                            echo "API de $AMBIENTE arriba"
                            exit 0
                        fi
                        echo "Esperando a la API ($i/48)..."
                        sleep 5
                    done
                    echo "La API no respondio; ultimos logs:"
                    docker compose logs --tail=80 api
                    exit 1
                '''
            }
        }
        stage('Limpiar') {
            steps {
                sh 'docker image prune -f'
            }
        }
    }

    post {
        success {
            echo "Ruta Viva desplegada en ${env.AMBIENTE}"
        }
        failure {
            echo 'Falló el despliegue, revisa la consola'
        }
        always {
            sh 'rm -f .env'
        }
    }
}
