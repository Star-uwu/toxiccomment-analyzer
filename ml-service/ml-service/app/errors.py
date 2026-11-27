class MlServiceError(Exception):
    """Базовая ошибка сервиса."""
    code = "ML_ERROR"
    status = 500


class ModelUnavailableError(MlServiceError):
    code = "MODEL_UNAVAILABLE"
    status = 503


class EmptyTextError(MlServiceError):
    code = "EMPTY_TEXT"
    status = 400


class InvalidInputError(MlServiceError):
    code = "INVALID_INPUT"
    status = 400
