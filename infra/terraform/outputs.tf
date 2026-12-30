output "dynamo_info" {
  value = {
    name = aws_dynamodb_table.reports.name
    arn  = aws_dynamodb_table.reports.arn
  }
}

output "apigw_info" {
  value = {
    name = aws_apigatewayv2_api.reports.name
    url  = aws_apigatewayv2_stage.this.invoke_url
  }
}

output "endpoint_urls" {
  value = [
    for name, route in local.lambdas : {
      name   = name
      method = route.method
      path   = route.path
      url    = "${aws_apigatewayv2_stage.this.invoke_url}${route.path}"
    }
  ]
}

output "bucket" {
  value = aws_s3_bucket.reports.bucket
}
