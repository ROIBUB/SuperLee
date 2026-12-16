"""Writes docs/openapi.json and docs/SuperLee.postman_collection.json from a running application.

Usage: python scripts/export_api.py [base url]
"""
import json
import pathlib
import sys
import urllib.request

base = sys.argv[1] if len(sys.argv) > 1 else 'http://localhost:8081'
docs = pathlib.Path(__file__).resolve().parent.parent / 'docs'
docs.mkdir(exist_ok=True)

with urllib.request.urlopen(base + '/v3/api-docs') as response:
    spec = json.load(response)
spec.pop('servers', None)
(docs / 'openapi.json').write_text(json.dumps(spec, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')


def example(schema, depth=0):
    if '$ref' in schema:
        schema = spec['components']['schemas'][schema['$ref'].split('/')[-1]]
    kind = schema.get('type')
    if 'enum' in schema:
        return schema['enum'][0]
    if kind == 'object' or 'properties' in schema:
        return {name: example(value, depth + 1) for name, value in schema.get('properties', {}).items()} if depth < 4 else {}
    if kind == 'array':
        return [example(schema['items'], depth + 1)]
    if kind in ('integer', 'number'):
        return 1
    if kind == 'boolean':
        return True
    return {'date': '2030-01-01', 'date-time': '2030-01-01T08:00:00Z'}.get(schema.get('format'), '')


folders = {}
for path, operations in spec['paths'].items():
    for method, operation in operations.items():
        url = '{{baseUrl}}' + path.replace('{', ':').replace('}', '')
        query = [{'key': p['name'], 'value': '', 'disabled': not p.get('required', False)}
                 for p in operation.get('parameters', []) if p['in'] == 'query']
        headers = [{'key': p['name'], 'value': 'postman'} for p in operation.get('parameters', []) if p['in'] == 'header']
        request = {'method': method.upper(), 'header': headers,
                   'url': {'raw': url, 'host': ['{{baseUrl}}'], 'path': path.strip('/').replace('{', ':').replace('}', '').split('/'),
                           'query': query}}
        body = operation.get('requestBody', {}).get('content', {}).get('application/json')
        if body:
            headers.append({'key': 'Content-Type', 'value': 'application/json'})
            request['body'] = {'mode': 'raw', 'raw': json.dumps(example(body['schema']), indent=2)}
        item = {'name': operation.get('summary') or f'{method.upper()} {path}', 'request': request}
        if path in ('/api/v1/auth/login', '/api/v1/auth/demo') and method == 'post':
            item['event'] = [{'listen': 'test', 'script': {'exec': [
                "if (pm.response.code === 200) pm.collectionVariables.set('token', pm.response.json().accessToken);"]}}]
        folders.setdefault(operation.get('tags', ['Other'])[0], []).append(item)

collection = {
    'info': {'name': 'SuperLee API', 'schema': 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
             'description': 'Run "Log in" first. It stores the access token for all other requests.'},
    'auth': {'type': 'bearer', 'bearer': [{'key': 'token', 'value': '{{token}}', 'type': 'string'}]},
    'variable': [{'key': 'baseUrl', 'value': 'http://localhost:8081'}, {'key': 'token', 'value': ''}],
    'item': [{'name': name, 'item': items} for name, items in sorted(folders.items())],
}
(docs / 'SuperLee.postman_collection.json').write_text(json.dumps(collection, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
print(len(spec['paths']), 'paths,', sum(len(v) for v in folders.values()), 'operations')
