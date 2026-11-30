# Custom Rule SPI & Extensibility

ViewLint allows organizations to write custom static analysis rules without modifying the core codebase.

## Mechanism
1. **API Dependency**: Include `io.github.dev-vikas-soni:viewlint-api` in your custom rule module.
2. **Implement Rule Provider**: Implement `ViewlintRule` and `ViewlintRuleProvider`.
3. **Register Service Provider**: Register your provider in `META-INF/services/com.viewlint.api.ViewlintRuleProvider`.
4. **Declare Dependency**: In consuming Android projects, declare custom rules on the `viewlintRules` Gradle configuration.
