export class DigitalChatError extends Error {
  constructor(message, code = 'DIGITALCHAT_ERROR', details = {}) {
    super(message);
    this.name = this.constructor.name;
    this.code = code;
    this.details = details;
  }
}

export class ApiError extends DigitalChatError {
  constructor(message, status, code = 'API_ERROR', requestId = '') {
    super(message, code, { status, requestId });
    this.status = status;
    this.requestId = requestId;
  }
}

export class TokenError extends ApiError {
  constructor(message = 'Invalid or revoked bot token') {
    super(message, 401, 'TOKEN_INVALID');
  }
}

export class RateLimitError extends ApiError {
  constructor(message = 'Rate limit exceeded', retryAfter = 1) {
    super(message, 429, 'RATE_LIMIT');
    this.retryAfter = retryAfter;
  }
}

export class NetworkError extends DigitalChatError {
  constructor(message = 'Network request failed', cause = null) {
    super(message, 'NETWORK_ERROR', { cause: cause?.message || '' });
  }
}

export class ValidationError extends DigitalChatError {
  constructor(message) {
    super(message, 'VALIDATION_ERROR');
  }
}

export class WebhookError extends DigitalChatError {
  constructor(message) {
    super(message, 'WEBHOOK_ERROR');
  }
}
