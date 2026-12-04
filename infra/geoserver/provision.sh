#!/bin/sh
set -eu

# Idempotent GeoServer REST provisioning (Section 9.1 of docs/system-design.md): workspace `las`,
# a PostGIS datastore scoped to the `pub` schema (so the backend's Flyway migrations, not this
# script, own the view definitions), the two SLD styles, and the `pub.*` views as layers.

GS_URL="${LAS_GEOSERVER_URL:-http://geoserver:8080/geoserver}"
GS_AUTH="admin:${LAS_GEOSERVER_ADMIN_PASSWORD}"
WORKSPACE="las"
STORE="las-db"
STYLES_DIR="$(dirname "$0")/styles"

exists() {
  status=$(curl -s -u "$GS_AUTH" -o /dev/null -w "%{http_code}" "$1")
  [ "$status" = "200" ]
}

echo "Waiting for GeoServer REST API at $GS_URL ..."
until curl -s -o /dev/null -w "%{http_code}" "$GS_URL/rest/about/version.json" | grep -qE "200|401"; do
  sleep 3
done

# The image only applies GEOSERVER_ADMIN_PASSWORD to a brand-new data directory; a data volume
# that already existed from an earlier run keeps whatever password was set back then, which may
# still be the image's own built-in default. Detect that case and bring it in line with the
# configured password, so this script is idempotent across both a fresh and a pre-existing volume.
if ! exists "$GS_URL/rest/about/version.json"; then
  if curl -sf -u "admin:geoserver" -o /dev/null "$GS_URL/rest/about/version.json"; then
    echo "Admin password not yet set to the configured value; updating it"
    curl -sf -u "admin:geoserver" -H "Content-Type: application/json" -X PUT \
      -d "{\"newPassword\":\"${LAS_GEOSERVER_ADMIN_PASSWORD}\"}" \
      "$GS_URL/rest/security/self/password"
  fi
fi

until exists "$GS_URL/rest/about/version.json"; do
  sleep 3
done

if ! exists "$GS_URL/rest/workspaces/$WORKSPACE.json"; then
  echo "Creating workspace $WORKSPACE"
  curl -sf -u "$GS_AUTH" -H "Content-Type: application/json" -X POST \
    -d "{\"workspace\":{\"name\":\"$WORKSPACE\"}}" \
    "$GS_URL/rest/workspaces"
fi

if ! exists "$GS_URL/rest/workspaces/$WORKSPACE/datastores/$STORE.json"; then
  echo "Creating datastore $STORE (schema: pub)"
  curl -sf -u "$GS_AUTH" -H "Content-Type: application/json" -X POST -d @- \
    "$GS_URL/rest/workspaces/$WORKSPACE/datastores" <<EOF
{
  "dataStore": {
    "name": "$STORE",
    "connectionParameters": {
      "dbtype": "postgis",
      "host": "$LAS_DB_HOST",
      "port": "$LAS_DB_PORT",
      "database": "$LAS_DB_NAME",
      "schema": "pub",
      "user": "$LAS_DB_USER",
      "passwd": "$LAS_DB_PASSWORD",
      "Expose primary keys": "true"
    }
  }
}
EOF
fi

for style in parcels kebele-boundaries; do
  if ! exists "$GS_URL/rest/styles/$style.json"; then
    echo "Creating style $style"
    curl -sf -u "$GS_AUTH" -H "Content-Type: application/vnd.ogc.sld+xml" -X POST \
      --data-binary "@$STYLES_DIR/$style.sld" \
      "$GS_URL/rest/styles?name=$style"
  fi
done

publish_layer() {
  view_name="$1"
  style_name="$2"
  if ! exists "$GS_URL/rest/workspaces/$WORKSPACE/datastores/$STORE/featuretypes/$view_name.json"; then
    echo "Publishing layer $view_name"
    curl -sf -u "$GS_AUTH" -H "Content-Type: application/json" -X POST \
      -d "{\"featureType\":{\"name\":\"$view_name\",\"nativeName\":\"$view_name\"}}" \
      "$GS_URL/rest/workspaces/$WORKSPACE/datastores/$STORE/featuretypes"
  fi
  curl -sf -u "$GS_AUTH" -H "Content-Type: application/json" -X PUT \
    -d "{\"layer\":{\"defaultStyle\":{\"name\":\"$style_name\"}}}" \
    "$GS_URL/rest/layers/$WORKSPACE:$view_name"
}

publish_layer "parcels_current" "parcels"
publish_layer "kebele_boundaries" "kebele-boundaries"

echo "GeoServer provisioning complete."
