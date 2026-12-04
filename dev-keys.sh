#!/bin/sh
# Creates the local RSA key pairs: service tokens and user tokens
set -eu
dir="$(dirname "$0")/keys"
mkdir -p "$dir"
create() {
    [ -e "$dir/$1.key.pem" ] && { echo "$1 keys already exist"; return 0; }
    (umask 077 && openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$dir/$1.key.pem" 2>/dev/null)
    openssl pkey -in "$dir/$1.key.pem" -pubout -out "$dir/$1.pub.pem"
    echo "$1 keys created in $dir"
}
create b2b-bff
create user
