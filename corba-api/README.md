# CORBA API Module

This module contains **generated** Java classes from IDL files.

## Generated Artifacts
- Stubs (client-side proxies)
- Helpers (marshalling/unmarshalling)
- Holders (in/out/inout parameters)
- POA Skeletons (server-side base classes like `_POA*` and `_*POATie`)

## Build Process
1. IDL files are unpacked from `corba-idl` dependency
2. JacORB `idlj` compiler generates Java sources during `generate-sources` phase
3. Generated sources are automatically added to the build path

## Usage
Run `mvn clean install` from parent to generate classes.

Generated files will be in: `target/generated-sources/idl/`

**Note:** Do NOT manually edit generated files. All changes must be made in the IDL files.
