class DomainError(Exception):
    def __init__(self, code: str = "AI_UNAVAILABLE", message: str = "AI service unavailable"):
        self.code = code
        self.message = message
        super().__init__(code)


class InternalAuthError(Exception):
    pass
