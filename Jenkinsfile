pipeline {
    agent any

    environment {
        COMPOSE_PROJECT_NAME = 'ruta'
        COMPOSE_FILE = 'docker-compose.yml'
        ENV_FILE = credentials('ruta-env')
    }

    stages {
        stage('Preparar .env') {
            steps {
                sh 'cp "$ENV_FILE" .env'
            }
        }
        stage('Parar servicios') {
            steps {
                sh 'docker compose down || true'
            }
        }
        stage('Eliminar imágenes') {
            steps {
                sh 'docker rmi -f ruta-front:v1.0 ruta-api:v1.0 || true'
            }
        }
        stage('Construir imágenes') {
            steps {
                sh 'docker compose build --no-cache'
            }
        }
        stage('Levantar servicios') {
            steps {
                sh 'docker compose up -d --force-recreate'
            }
        }
        stage('Verificar') {
            steps {
                // Spring + MySQL tardan en arrancar: esperamos hasta 2.5 min
                sh '''
                    for i in $(seq 1 30); do
                        if curl -fs http://localhost:8091/api/health; then
                            echo ""
                            echo "API arriba"
                            exit 0
                        fi
                        echo "Esperando a la API ($i/30)..."
                        sleep 5
                    done
                    echo "La API no respondio; ultimos logs:"
                    docker compose logs --tail=80 ruta-api
                    exit 1
                '''
            }
        }
    }

    post {
        success {
            echo 'Ruta Viva desplegada correctamente'
        }
        failure {
            echo 'Falló el despliegue, revisa la consola'
        }
        always {
            sh 'rm -f .env'
        }
    }
}
