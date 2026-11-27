"""Prediction Response: схемы запросов и ответов."""
from typing import List, Optional

from pydantic import BaseModel, Field


class PredictRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=5000)


class BatchRequest(BaseModel):
    texts: List[str] = Field(..., min_length=1, max_length=64)


class CategoryScore(BaseModel):
    key: str = Field(..., description="Машинное имя метки, например 'insult'")
    name: str = Field(..., description="Отображаемое имя, например 'Insult'")
    description: str
    score: float = Field(..., ge=0, le=1)
    detected: bool


class PredictResponse(BaseModel):
    is_toxic: bool
    score: float = Field(..., ge=0, le=1, description="Вероятность токсичности (метка toxicity)")
    confidence: float = Field(..., ge=0.5, le=1, description="Уверенность в выбранном решении")
    categories: List[CategoryScore]
    model_name: str


class BatchResponse(BaseModel):
    results: List[PredictResponse]


class HealthResponse(BaseModel):
    status: str  # ok | unavailable
    model_name: str
    model_loaded: bool
    device: Optional[str] = None
    labels: List[str] = []
    declared_languages: List[str] = []
    error: Optional[str] = None


class ErrorResponse(BaseModel):
    code: str
    message: str
