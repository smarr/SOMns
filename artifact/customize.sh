#!/bin/bash -eux

echo ""
echo "Customize Image"
echo ""

cd ~/
## Create Links on Desktop
mkdir -p ~/Desktop
cat > "$HOME/Desktop/eclipse" <<EOF
#!/bin/sh
exec "$HOME/eclipse/eclipse" -vm "$HOME/$REPO_NAME/libs/jvmci/bin/java" "\$@"
EOF
chmod +x "$HOME/Desktop/eclipse"

ln -s ~/${REPO_NAME} ~/Desktop/${REPO_NAME}
ln -s ~/${REPO_NAME}/README.md ~/Desktop/README.md

echo ""
echo "Customization Done"
echo ""
