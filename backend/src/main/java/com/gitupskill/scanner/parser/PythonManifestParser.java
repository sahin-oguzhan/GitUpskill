package com.gitupskill.scanner.parser;

import com.gitupskill.domain.ArtifactType;
import com.gitupskill.domain.DetectedSkillSignal;
import com.gitupskill.scanner.ArtifactFile;
import com.gitupskill.scanner.ArtifactParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Parses Python requirements*.txt and pyproject.toml manifests for Python core, web frameworks
 * (FastAPI/Django/Flask), data stores, search/vector DBs, cloud SDKs, security, and pytest signals.
 */
@Component
public class PythonManifestParser implements ArtifactParser {

    @Override
    public ArtifactType artifactType() {
        return ArtifactType.PYTHON_MANIFEST;
    }

    @Override
    public boolean supportsPath(String normalizedPath) {
        if (normalizedPath == null) {
            return false;
        }
        String lower = normalizedPath.toLowerCase(Locale.ROOT);
        String fileName = lower.contains("/") ? lower.substring(lower.lastIndexOf('/') + 1) : lower;
        return fileName.equals("pyproject.toml")
                || fileName.equals("requirements.txt")
                || (fileName.startsWith("requirements-") && fileName.endsWith(".txt"))
                || (fileName.startsWith("requirements_") && fileName.endsWith(".txt"));
    }

    @Override
    public List<DetectedSkillSignal> parse(ArtifactFile file) {
        if (file == null || file.content() == null || file.content().isBlank()) {
            return List.of();
        }

        String lower = file.content().toLowerCase(Locale.ROOT);
        boolean isPyproject = file.filePath().toLowerCase(Locale.ROOT).endsWith("pyproject.toml");

        List<DetectedSkillSignal> signals = new ArrayList<>();

        int pyBonus = (isPyproject ? 35 : 0) + (containsAny(lower, "pydantic", "mypy", "ruff") ? 35 : 0);
        signals.add(signal("python-core", file, 210, pyBonus,
                isPyproject ? "Modern Python pyproject.toml project" : "Python requirements manifest"));

        if (containsAny(lower, "fastapi", "django", "flask", "starlette", "litestar")) {
            int webBonus = containsAny(lower, "pydantic", "uvicorn", "gunicorn", "djangorestframework") ? 55 : 20;
            signals.add(signal("python-web", file, 260, webBonus, "Python web API framework (FastAPI/Django/Flask)"));
        }

        if (containsAny(lower, "python-jose", "pyjwt", "authlib", "passlib", "slowapi", "django-cors-headers")) {
            signals.add(signal("api-security", file, 260, 45, "Python JWT / OAuth2 / API hardening dependencies"));
        }

        if (containsAny(lower, "strawberry-graphql", "graphene", "ariadne", "grpcio")) {
            signals.add(signal("graphql-grpc", file, 250, 45, "Python GraphQL / gRPC integration"));
        }

        if (containsAny(lower, "psycopg", "asyncpg", "sqlalchemy", "sqlmodel", "alembic", "pymysql", "tortoise-orm")) {
            int dbBonus = containsAny(lower, "alembic", "asyncpg", "sqlalchemy") ? 45 : 15;
            signals.add(signal("postgresql", file, 220, dbBonus, "Python SQL / SQLAlchemy / Alembic persistence"));
        }

        if (containsAny(lower, "pymongo", "motor", "beanie", "mongoengine")) {
            signals.add(signal("mongodb", file, 220, 30, "Python MongoDB driver / ODM"));
        }

        if (containsAny(lower, "redis", "aioredis", "fakeredis")) {
            signals.add(signal("redis", file, 220, 30, "Python Redis caching client"));
        }

        if (containsAny(lower, "confluent-kafka", "kafka-python", "aiokafka", "celery", "pika", "kombu", "nats-py")) {
            signals.add(signal("apache-kafka", file, 270, 45, "Python Kafka / RabbitMQ / Celery / NATS messaging"));
        }

        if (containsAny(lower, "elasticsearch", "opensearch-py", "pgvector", "qdrant-client", "pinecone", "weaviate-client", "chromadb")) {
            signals.add(signal("search-vector-db", file, 260, 50, "Python Search / Vector DB integration"));
        }

        if (containsAny(lower, "boto3", "aioboto3", "botocore")) {
            signals.add(signal("aws-cloud", file, 250, 45, "AWS boto3 SDK integration in Python"));
        }

        if (containsAny(lower, "google-cloud-", "azure-")) {
            signals.add(signal("gcp-azure-cloud", file, 250, 45, "GCP / Azure SDK integration in Python"));
        }

        if (containsAny(lower, "pytest", "hypothesis", "testcontainers")) {
            int testBonus = containsAny(lower, "pytest-asyncio", "pytest-cov", "testcontainers") ? 65 : 25;
            signals.add(signal("automated-testing", file, 220, testBonus, "Automated Python pytest test suite"));
        }

        boolean hasStandardMl = containsAny(lower,
                "torch", "tensorflow", "jax", "scikit-learn", "sklearn", "keras",
                "xgboost", "lightgbm", "catboost", "pytorch-lightning", "lightning", "accelerate");
        boolean hasRoboticsOrVisionMl = containsAny(lower,
                "opencv-python", "opencv-contrib-python", "mujoco", "dm-control",
                "isaacgym", "gymnasium", "pybullet", "open3d", "ultralytics", "mediapipe");
        if (hasStandardMl || hasRoboticsOrVisionMl) {
            int mlBonus = containsAny(lower, "torch", "tensorflow", "jax", "pytorch-lightning", "mujoco", "isaacgym") ? 55 : 35;
            String mlSummary = hasRoboticsOrVisionMl && !hasStandardMl
                    ? "Python computer vision & robotics simulation (OpenCV/MuJoCo/Gymnasium)"
                    : "Python ML framework (PyTorch/TensorFlow/JAX/scikit-learn)";
            signals.add(signal("ai-ml-core", file, 260, mlBonus, mlSummary));
        }

        if (containsAny(lower, "rclpy", "rospy", "rosbags", "roslibpy", "mavsdk", "pymavlink", "dronekit")) {
            signals.add(signal("embedded-rtos", file, 250, 45,
                    "Python robotics middleware / flight control (ROS/ROS2/MAVLink)"));
        }

        if (containsAny(lower,
                "transformers", "langchain", "llama-index", "llama_index", "openai", "anthropic",
                "litellm", "vllm", "ollama", "sentence-transformers", "peft", "diffusers",
                "huggingface-hub", "huggingface_hub", "dspy", "instructor", "outlines")) {
            int llmBonus = containsAny(lower, "langchain", "llama-index", "llama_index", "transformers", "vllm") ? 50 : 30;
            signals.add(signal("llm-genai", file, 270, llmBonus, "Python LLM / GenAI stack (Transformers/LangChain/OpenAI)"));
        }

        if (containsAny(lower,
                "mlflow", "wandb", "dvc", "onnx", "onnxruntime", "bentoml", "optuna",
                "tritonclient", "tensorrt", "kubeflow", "feast", "evidently", "great-expectations")) {
            int mlopsBonus = containsAny(lower, "onnxruntime", "tritonclient", "bentoml", "mlflow") ? 50 : 30;
            signals.add(signal("mlops-serving", file, 290, mlopsBonus, "Python MLOps & model serving tooling"));
        }

        return signals;
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private DetectedSkillSignal signal(String skillId, ArtifactFile file, int base, int bonus, String summary) {
        return new DetectedSkillSignal(
                skillId, file.repositoryName(), file.filePath(), ArtifactType.PYTHON_MANIFEST, base, bonus, summary);
    }
}
