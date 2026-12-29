resource "aws_lambda_function" "lambdas" {
  for_each = local.lambdas

  function_name = "${local.prefix}-${each.key}"
  role          = var.role_arn
  runtime       = var.lambda_runtime
  handler       = each.value.handler
  architectures = [var.lambda_architecture]

  filename         = local.jar
  source_code_hash = filebase64sha256(local.jar)

  memory_size = var.lambda_memory_mb
  timeout     = var.lambda_timeout_seconds

  dynamic "environment" {
    for_each = length(try(each.value.environment, {})) > 0 ? [each.value.environment] : []
    content {
      variables = environment.value
    }
  }

  depends_on = [
    aws_cloudwatch_log_group.lambdas_logs
  ]
}
