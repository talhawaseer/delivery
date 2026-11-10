"""Local development settings."""

from .base import *  # noqa: F401,F403

DEBUG = env("DEBUG", default=True)
