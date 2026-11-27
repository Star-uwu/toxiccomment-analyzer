"""FastAPI-приложение ML-сервиса."""
import logging
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, Request
from fastapi.responses import JSONResponse

from . import config
from .classifier import ToxicityClassifier
from .errors import MlServiceError
from .model_loader import ModelLoader
from .schemas import (BatchRequest, BatchResponse, ErrorResponse, HealthResponse,
                      PredictRequest, PredictResponse)

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
log = logging.getLogger("ml.main")

loader = ModelLoader()
classifier = ToxicityClassifier(loader)


@asynccontextmanager
async def lifespan(app: FastAPI):
    try:
        loader.load()  # прогрев; при ошибке сервис живёт, /health покажет причину
    except MlServiceError as e:
        log.error("Прогрев не удался: %s", e)
    yield


app = FastAPI(title="ToxicComment ML Service", version="1.0.0", lifespan=lifespan)


def get_classifier() -> ToxicityClassifier:
    return classifier


@app.exception_handler(MlServiceError)
async def ml_error_handler(_: Request, exc: MlServiceError):
    return JSONResponse(status_code=exc.status, content={"code": exc.code, "message": str(exc)})


@app.get("/health", response_model=HealthResponse)
def health():
    return HealthResponse(
        status="ok" if loader.loaded else "unavailable",
        model_name=loader.model_name, model_loaded=loader.loaded, device=loader.device,
        labels=loader.labels, declared_languages=config.DECLARED_LANGUAGES, error=loader.last_error,
    )


@app.post("/predict", response_model=PredictResponse,
          responses={400: {"model": ErrorResponse}, 503: {"model": ErrorResponse}})
def predict(req: PredictRequest, clf: ToxicityClassifier = Depends(get_classifier)):
    return clf.predict(req.text)


@app.post("/predict/batch", response_model=BatchResponse,
          responses={400: {"model": ErrorResponse}, 503: {"model": ErrorResponse}})
def predict_batch(req: BatchRequest, clf: ToxicityClassifier = Depends(get_classifier)):
    return BatchResponse(results=clf.predict_batch(req.texts))
