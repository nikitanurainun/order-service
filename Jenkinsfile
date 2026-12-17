pipeline {
    agent {
        label 'windows'
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Mengambil source code Order Service'
                checkout scm
            }
        }

        stage('Environment Check') {
            steps {
                bat 'java -version'
                bat 'git --version'
                bat 'docker --version'
            }
        }

        stage('Build') {
            steps {
                echo 'Build Order Service'
                bat 'mvnw.cmd clean compile'
            }
        }

        stage('Test') {
            steps {
                echo 'Testing Order Service'
                bat 'mvnw.cmd test'
            }
        }

        stage('Package') {
            steps {
                echo 'Membuat file JAR'
                bat 'mvnw.cmd package -DskipTests'
            }
        }

        stage('Docker Build') {
            steps {
                echo 'Membuat Docker Image Order Service'
                bat 'docker build -t abl-cicd/order-service:latest .'
            }
        }

        stage('Docker Image Verification') {
            steps {
                echo 'Memeriksa Docker Image Order Service'
                bat 'docker image inspect abl-cicd/order-service:latest --format "{{.Id}}"'
            }
        }
    }

    post {
        success {
            echo 'Order Service CI and Docker Build SUCCESS!'
        }

        failure {
            echo 'Order Service Pipeline FAILED!'
        }

        always {
            echo 'Order Service Pipeline Finished.'
        }
    }
}