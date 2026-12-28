output "dynamo_info" {
  value = {
    name = aws_dynamodb_table.reports.name
    arn  = aws_dynamodb_table.reports.arn
  }
}
